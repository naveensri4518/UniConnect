package com.uniconnect.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniconnect.dto.AiTriageInput;
import com.uniconnect.dto.AiTriageResult;
import com.uniconnect.dto.DepartmentRef;
import com.uniconnect.dto.HumanSupportGuidance;
import com.uniconnect.dto.TriageAssessRequest;
import com.uniconnect.dto.TriageAssessResponse;
import com.uniconnect.entity.Department;
import com.uniconnect.entity.StudentCase;
import com.uniconnect.entity.TriageRecord;
import com.uniconnect.enums.IssueNeed;
import com.uniconnect.enums.PriorityBadge;
import com.uniconnect.enums.SafetyResponse;
import com.uniconnect.exception.RateLimitExceededException;
import com.uniconnect.exception.ResourceNotFoundException;
import com.uniconnect.repository.CaseRepository;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.TriageRecordRepository;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs the Screen 2 assessment.
 *
 * Order of work: (1) load and check the case in a short transaction, (2) decide the outcome with no
 * database transaction open, so a slow AI call never holds a connection, (3) save in a second short transaction.
 *
 * Guardrails applied to every outcome, whichever engine produced it:
 *  - The safety answer (or crisis wording in the student's text) skips classification and escalates.
 *  - The student's own most-affecting card is never overridden, except "Not sure where to start".
 *  - Priority can only be raised above what the student chose, never lowered.
 *  - Department codes are checked against the seeded departments. Unknown codes are discarded.
 *  - Explanations that sound like a diagnosis are replaced with a plain routing sentence.
 *  - Nothing here books, reserves, or confirms an appointment.
 */
@Service
public class TriageService {

    static final int MAX_ASSESSMENTS_PER_CASE = 5;
    static final int MAX_DESCRIPTION_CHARS = 1000;
    static final int MAX_EXPLANATION_CHARS = 500;

    /**
     * Backstop for wording that suggests risk of self-harm. It is deliberately narrow, so ordinary
     * complaints (for example "unsafe food") do not trigger it. It is not a clinical screen.
     */
    private static final Pattern CRISIS_LANGUAGE = Pattern.compile(
            "\\b(suicid\\w*|kill(?:ing)? myself|end(?:ing)? my (?:own )?life|want(?:ed)? to die"
                    + "|hurt(?:ing)? myself|harm(?:ing)? myself|self[- ]?harm|don'?t want to (?:live|be alive)"
                    + "|no reason to live)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Wording that reads like a diagnosis. AI explanations containing it are discarded. */
    private static final Pattern DIAGNOSTIC_LANGUAGE = Pattern.compile(
            "\\b(diagnos\\w*|disorder|depression|bipolar|schizophreni\\w*|ptsd|adhd|ocd|anorexi\\w*|bulimi\\w*"
                    + "|mental illness|suffer(?:ing)? from)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\\n\\t]]");

    private final CaseService caseService;
    private final CaseRepository caseRepository;
    private final TriageRecordRepository triageRecordRepository;
    private final DepartmentRepository departmentRepository;
    private final GeminiService geminiService;
    private final ContextService contextService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate tx;

    public TriageService(CaseService caseService, CaseRepository caseRepository,
                         TriageRecordRepository triageRecordRepository, DepartmentRepository departmentRepository,
                         GeminiService geminiService, ContextService contextService, ObjectMapper objectMapper,
                         TransactionTemplate tx) {
        this.caseService = caseService;
        this.caseRepository = caseRepository;
        this.triageRecordRepository = triageRecordRepository;
        this.departmentRepository = departmentRepository;
        this.geminiService = geminiService;
        this.contextService = contextService;
        this.objectMapper = objectMapper;
        this.tx = tx;
    }

    public TriageAssessResponse assess(String accessToken, TriageAssessRequest request) {
        CaseSnapshot snapshot = tx.execute(status -> loadSnapshot(request, accessToken));
        String description = normalizeDescription(request.additionalDetails());

        boolean bypass = request.safetyResponse() != SafetyResponse.SAFE
                || CRISIS_LANGUAGE.matcher(description).find();

        Outcome outcome = bypass ? safetyBypass(snapshot, request) : classify(snapshot, request, description);

        // Once a case is escalated it stays escalated. Retaking the questions cannot quietly clear it.
        if (snapshot.alreadyEscalated() && !outcome.urgent()) {
            outcome = outcome.escalated(humanSupportGuidance());
        }

        Outcome finalOutcome = outcome;
        return tx.execute(status -> persist(snapshot, request, description, finalOutcome));
    }

    // ---------------------------------------------------------------- loading

    private CaseSnapshot loadSnapshot(TriageAssessRequest request, String accessToken) {
        StudentCase studentCase = caseService.requireCase(request.caseId(), accessToken);
        List<String> selected = List.copyOf(studentCase.getSelectedNeeds());

        if (!selected.contains(request.primaryCardId())) {
            throw new IllegalArgumentException("Pick one of the cards you selected on the first screen.");
        }
        if (triageRecordRepository.countByStudentCase_Id(studentCase.getId()) >= MAX_ASSESSMENTS_PER_CASE) {
            throw new RateLimitExceededException(
                    "This case has reached the limit of " + MAX_ASSESSMENTS_PER_CASE + " assessments.");
        }
        return new CaseSnapshot(studentCase.getId(), studentCase.getCaseCode(), selected,
                studentCase.isUrgentEscalation());
    }

    // ------------------------------------------------------------ safety path

    private Outcome safetyBypass(CaseSnapshot snapshot, TriageAssessRequest request) {
        IssueNeed primary = IssueNeed.fromCode(request.primaryCardId());
        IssueNeed secondary = firstOtherSelected(snapshot.selectedNeeds(), primary);
        return new Outcome(
                "SAFETY_BYPASS",
                primary.getCode(),
                secondary == null ? null : secondary.getCode(),
                PriorityBadge.URGENT_SAME_DAY,
                true,
                false,
                "We marked this case Urgent Same-Day and skipped the usual questions, so you can reach a person first.",
                null,
                null,
                humanSupportGuidance());
    }

    private HumanSupportGuidance humanSupportGuidance() {
        return new HumanSupportGuidance(
                "Please reach a person now",
                "What you shared matters, and a person should help you right away. UniConnect cannot call anyone "
                        + "for you, and because you are using it anonymously, nobody here can reach out to you.",
                List.of(
                        "If you are in immediate danger, call your local emergency number now.",
                        "Contact campus security or the counseling line. The “SOS · Get help now” button shows campus contacts.",
                        "Tell someone near you that you need support, such as a friend, a warden, or a faculty member.",
                        "You can keep using UniConnect afterwards. Your case is saved as Urgent Same-Day."));
    }

    // ---------------------------------------------------- classification path

    private Outcome classify(CaseSnapshot snapshot, TriageAssessRequest request, String description) {
        List<Department> departments = departmentRepository.findByActiveTrueOrderByNameAsc();
        Map<String, Department> departmentsByCode = departments.stream()
                .collect(Collectors.toMap(Department::getCode, d -> d));

        AiTriageInput input = new AiTriageInput(
                snapshot.selectedNeeds(),
                request.primaryCardId(),
                description,
                request.urgencyResponse(),
                departments.stream().map(d -> new DepartmentRef(d.getCode(), d.getName())).toList());

        AiTriageResult suggestion = geminiService.classify(input);

        // Primary need: the student's choice wins. Only "Not sure where to start" may be re-mapped.
        IssueNeed studentPrimary = IssueNeed.fromCode(request.primaryCardId());
        IssueNeed primary = studentPrimary;
        if (studentPrimary == IssueNeed.NOT_SURE) {
            IssueNeed suggested = parseNeed(suggestion.primaryNeed());
            if (suggested != null) {
                primary = suggested;
            }
        }

        IssueNeed secondary = pickSecondary(snapshot.selectedNeeds(), suggestion, primary);

        DepartmentRef primaryDepartment = resolveDepartment(suggestion.primaryDepartmentCode(), primary, departmentsByCode);
        DepartmentRef secondaryDepartment = secondary == null
                ? null
                : resolveDepartment(suggestion.secondaryDepartmentCode(), secondary, departmentsByCode);
        if (primaryDepartment != null && secondaryDepartment != null
                && primaryDepartment.code().equals(secondaryDepartment.code())) {
            secondaryDepartment = null;
        }

        // Priority can only go up from what the student chose.
        PriorityBadge priority = PriorityBadge.max(request.urgencyResponse(), parseBadge(suggestion.priorityBadge()));
        boolean urgent = suggestion.urgentEscalation();
        if (urgent) {
            priority = PriorityBadge.URGENT_SAME_DAY;
        }

        boolean needsReview = primaryDepartment == null;

        String explanation = acceptableExplanation(suggestion.explanation());
        if (explanation == null) {
            explanation = buildExplanation(primary, secondary, primaryDepartment, secondaryDepartment, needsReview);
        }

        return new Outcome(
                suggestion.source(),
                primary.getCode(),
                secondary == null ? null : secondary.getCode(),
                priority,
                urgent,
                needsReview,
                explanation,
                primaryDepartment,
                secondaryDepartment,
                urgent ? humanSupportGuidance() : null);
    }

    /** Second need must be one of the cards the student selected, and not the primary or "Not sure". */
    private static IssueNeed pickSecondary(List<String> selected, AiTriageResult suggestion, IssueNeed primary) {
        IssueNeed suggested = parseNeed(suggestion.secondaryNeed());
        if (suggested != null && suggested != primary && suggested != IssueNeed.NOT_SURE
                && selected.contains(suggested.getCode())) {
            return suggested;
        }
        return firstOtherSelected(selected, primary);
    }

    private static IssueNeed firstOtherSelected(List<String> selected, IssueNeed primary) {
        for (String code : selected) {
            IssueNeed need = IssueNeed.fromCode(code);
            if (need != primary && need != IssueNeed.NOT_SURE) {
                return need;
            }
        }
        return null;
    }

    /**
     * Accepts the suggested department code only if it is one of the seeded departments.
     * Otherwise falls back to the default department for the need. Returns null when nothing fits.
     */
    private static DepartmentRef resolveDepartment(String suggestedCode, IssueNeed need,
                                                   Map<String, Department> departmentsByCode) {
        Department department = suggestedCode == null ? null : departmentsByCode.get(suggestedCode.trim());
        if (department == null) {
            String fallback = NeedDepartments.codeFor(need);
            department = fallback == null ? null : departmentsByCode.get(fallback);
        }
        return department == null ? null : new DepartmentRef(department.getCode(), department.getName());
    }

    private static IssueNeed parseNeed(String code) {
        if (code == null) {
            return null;
        }
        String trimmed = code.trim();
        return Arrays.stream(IssueNeed.values()).filter(n -> n.getCode().equals(trimmed)).findFirst().orElse(null);
    }

    private static PriorityBadge parseBadge(String value) {
        if (value == null) {
            return null;
        }
        try {
            return PriorityBadge.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /** Returns the AI explanation if it is short and does not read like a diagnosis. Otherwise null. */
    private static String acceptableExplanation(String text) {
        if (text == null) {
            return null;
        }
        String cleaned = text.replaceAll("\\s+", " ").trim();
        if (cleaned.isEmpty() || cleaned.length() > MAX_EXPLANATION_CHARS
                || DIAGNOSTIC_LANGUAGE.matcher(cleaned).find()) {
            return null;
        }
        return cleaned;
    }

    private static String buildExplanation(IssueNeed primary, IssueNeed secondary, DepartmentRef primaryDepartment,
                                           DepartmentRef secondaryDepartment, boolean needsReview) {
        if (needsReview) {
            return "We couldn't clearly match what you shared to one team, so this is marked Needs Review. "
                    + "Your selections and timeline are saved.";
        }
        StringBuilder text = new StringBuilder();
        if (primary == IssueNeed.NOT_SURE) {
            text.append("From what you wrote, ");
        } else {
            text.append("“").append(primary.getLabel()).append("” is affecting you most, so ");
        }
        text.append(primaryDepartment.name()).append(" is a good first stop.");
        if (secondary != null && secondaryDepartment != null) {
            text.append(" “").append(secondary.getLabel()).append("” may also be worth raising with ")
                    .append(secondaryDepartment.name()).append(".");
        }
        return text.toString();
    }

    // ------------------------------------------------------------ persistence

    private TriageAssessResponse persist(CaseSnapshot snapshot, TriageAssessRequest request, String description,
                                         Outcome outcome) {
        StudentCase studentCase = caseRepository.findById(snapshot.caseId())
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));

        TriageRecord record = new TriageRecord();
        record.setStudentCase(studentCase);
        record.setSelectedTags(toJson(snapshot.selectedNeeds()));
        record.setPrimaryCardId(request.primaryCardId());
        record.setStudentDescription(description.isEmpty() ? null : description);
        record.setSafetyResponse(request.safetyResponse());
        record.setUrgencyResponse(request.urgencyResponse());
        record.setAiResult(toJson(aiResultJson(outcome)));
        TriageRecord saved = triageRecordRepository.save(record);

        studentCase.setPrimaryNeedId(outcome.primaryNeedId());
        studentCase.setSecondaryNeedId(outcome.secondaryNeedId());
        studentCase.setPriorityBadge(outcome.priority());
        studentCase.setUrgentEscalation(outcome.urgent());
        caseRepository.save(studentCase);
        contextService.ensureBullets(studentCase); // Creates the three context capsules on the first triage.

        return toResponse(snapshot.caseCode(), outcome, saved.getCreatedAt());
    }

    private static Map<String, Object> aiResultJson(Outcome outcome) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("source", outcome.source());
        json.put("primaryNeedId", outcome.primaryNeedId());
        json.put("secondaryNeedId", outcome.secondaryNeedId());
        json.put("priorityBadge", outcome.priority().name());
        json.put("urgentEscalation", outcome.urgent());
        json.put("needsReview", outcome.needsReview());
        json.put("primaryDepartmentCode", outcome.primaryDepartment() == null ? null : outcome.primaryDepartment().code());
        json.put("secondaryDepartmentCode", outcome.secondaryDepartment() == null ? null : outcome.secondaryDepartment().code());
        json.put("explanation", outcome.explanation());
        return json;
    }

    private static TriageAssessResponse toResponse(String caseCode, Outcome outcome, LocalDateTime createdAt) {
        IssueNeed primary = IssueNeed.fromCode(outcome.primaryNeedId());
        IssueNeed secondary = outcome.secondaryNeedId() == null ? null : IssueNeed.fromCode(outcome.secondaryNeedId());
        return new TriageAssessResponse(
                caseCode,
                outcome.source(),
                outcome.urgent(),
                outcome.needsReview(),
                outcome.priority().name(),
                outcome.priority().getLabel(),
                primary.getCode(),
                primary.getLabel(),
                secondary == null ? null : secondary.getCode(),
                secondary == null ? null : secondary.getLabel(),
                outcome.primaryDepartment(),
                outcome.secondaryDepartment(),
                outcome.explanation(),
                outcome.humanSupport(),
                createdAt);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize triage data", ex);
        }
    }

    private static String normalizeDescription(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = CONTROL_CHARS.matcher(raw).replaceAll(" ").trim();
        return cleaned.length() > MAX_DESCRIPTION_CHARS ? cleaned.substring(0, MAX_DESCRIPTION_CHARS) : cleaned;
    }

    // ----------------------------------------------------------- value types

    private record CaseSnapshot(Long caseId, String caseCode, List<String> selectedNeeds, boolean alreadyEscalated) {
    }

    private record Outcome(
            String source,
            String primaryNeedId,
            String secondaryNeedId,
            PriorityBadge priority,
            boolean urgent,
            boolean needsReview,
            String explanation,
            DepartmentRef primaryDepartment,
            DepartmentRef secondaryDepartment,
            HumanSupportGuidance humanSupport) {

        Outcome escalated(HumanSupportGuidance guidance) {
            return new Outcome(source, primaryNeedId, secondaryNeedId, PriorityBadge.URGENT_SAME_DAY, true,
                    needsReview, explanation, primaryDepartment, secondaryDepartment, guidance);
        }
    }
}

package com.uniconnect.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniconnect.dto.AssignedDepartment;
import com.uniconnect.dto.BulletUpdate;
import com.uniconnect.dto.ContextBulletView;
import com.uniconnect.dto.ContextPreviewResponse;
import com.uniconnect.dto.ContextView;
import com.uniconnect.dto.UpdateContextRequest;
import com.uniconnect.dto.WithheldBullet;
import com.uniconnect.entity.Appointment;
import com.uniconnect.entity.ContextBullet;
import com.uniconnect.entity.Department;
import com.uniconnect.entity.StudentCase;
import com.uniconnect.entity.TriageRecord;
import com.uniconnect.enums.AppointmentStatus;
import com.uniconnect.enums.IssueNeed;
import com.uniconnect.exception.ResourceNotFoundException;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.CaseRepository;
import com.uniconnect.repository.ContextBulletRepository;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.TriageRecordRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The student's context capsules: three short bullets about the case that a department may be shown.
 * They are built from the check-in cards, the triage result, and the priority. The free-text description
 * is never copied in, because it can hold details the student did not mean to share.
 * Who may see a bullet is decided by PrivacyService.
 */
@Service
public class ContextService {

    static final int BULLET_COUNT = 3;

    /** Capsule 3 for an escalated case, where the safety path skipped department matching. */
    public static final String URGENT_ROUTING_TEXT =
            "Routed to urgent human support first. Department matching can follow once you have spoken to someone.";

    /** What Capsule 3 said for escalated cases before Priority 7. SchemaMigrator rewrites it if the student never edited it. */
    public static final String LEGACY_URGENT_ROUTING_TEXT =
            "No single team matched yet, so a coordinator needs to match the right one.";

    /**
     * Wording that signals health or emotional context. When a student edits a bullet and it now contains one of
     * these, the bullet becomes clinical automatically. Never applied to text we generated ourselves.
     */
    private static final Pattern CLINICAL_TERMS = Pattern.compile(
            "\\b(mental|anxiety|anxious|depress\\w*|panic|therap\\w*|counsel\\w*|medic\\w*|diagnos\\w*|doctor|clinic\\w*"
                    + "|health|illness|sick|suicid\\w*|self[- ]?harm|trauma\\w*|overwhelm\\w*|disorder)\\b",
            Pattern.CASE_INSENSITIVE);

    private final CaseRepository caseRepository;
    private final ContextBulletRepository bulletRepository;
    private final TriageRecordRepository triageRecordRepository;
    private final DepartmentRepository departmentRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrivacyService privacyService;
    private final ObjectMapper objectMapper;

    public ContextService(CaseRepository caseRepository, ContextBulletRepository bulletRepository,
                          TriageRecordRepository triageRecordRepository, DepartmentRepository departmentRepository,
                          AppointmentRepository appointmentRepository, PrivacyService privacyService,
                          ObjectMapper objectMapper) {
        this.caseRepository = caseRepository;
        this.bulletRepository = bulletRepository;
        this.triageRecordRepository = triageRecordRepository;
        this.departmentRepository = departmentRepository;
        this.appointmentRepository = appointmentRepository;
        this.privacyService = privacyService;
        this.objectMapper = objectMapper;
    }

    // ------------------------------------------------------------------ generation

    /**
     * Creates the three bullets once triage exists. Does nothing if they already exist, so a student's edits
     * are never overwritten, and does nothing before triage because there is nothing to summarize yet.
     * Called when a case is triaged and when it is linked to an account.
     */
    @Transactional
    public void ensureBullets(StudentCase studentCase) {
        if (bulletRepository.existsByStudentCase_Id(studentCase.getId())) {
            return;
        }
        TriageRecord triage = triageRecordRepository.findFirstByStudentCase_IdOrderByIdDesc(studentCase.getId()).orElse(null);
        if (triage == null) {
            return;
        }

        JsonNode result = readJson(triage.getAiResult());
        IssueNeed primary = need(studentCase.getPrimaryNeedId());
        IssueNeed secondary = need(studentCase.getSecondaryNeedId());
        Department primaryDepartment = activeDepartment(text(result, "primaryDepartmentCode"));
        Department secondaryDepartment = activeDepartment(text(result, "secondaryDepartmentCode"));

        // 1. What the student reached out about.
        String situation = "Reached out about " + label(primary)
                + (secondary != null ? " and " + label(secondary) : "") + ".";
        boolean situationClinical = isClinicalNeed(primary) || isClinicalNeed(secondary);

        // 2. How soon they need support. An escalated case came from the safety question, so it is protected.
        String timeline = "Timeline: " + studentCase.getPriorityBadge().getLabel()
                + (studentCase.isUrgentEscalation() ? " (escalated)" : "") + ".";

        // 3. Where triage pointed them. The safety path skips department matching on purpose, so say that plainly
        //    instead of implying a match failed. That wording reveals the escalation, so it is protected.
        String routing;
        boolean routingClinical;
        if (studentCase.isUrgentEscalation() && primaryDepartment == null) {
            routing = URGENT_ROUTING_TEXT;
            routingClinical = true;
        } else if (primaryDepartment == null) {
            routing = "No single team matched yet, so a coordinator needs to match the right one.";
            routingClinical = false;
        } else {
            routing = "Suggested first stop: " + primaryDepartment.getName()
                    + (secondaryDepartment != null ? ", then " + secondaryDepartment.getName() : "") + ".";
            routingClinical = primaryDepartment.isClinical()
                    || (secondaryDepartment != null && secondaryDepartment.isClinical());
        }

        bulletRepository.saveAll(List.of(
                newBullet(studentCase, situation, situationClinical),
                newBullet(studentCase, timeline, studentCase.isUrgentEscalation()),
                newBullet(studentCase, routing, routingClinical)));
    }

    private static ContextBullet newBullet(StudentCase studentCase, String content, boolean clinical) {
        ContextBullet bullet = new ContextBullet();
        bullet.setStudentCase(studentCase);
        bullet.setContent(content);
        bullet.setClinical(clinical);
        return bullet;
    }

    /** Only the "Feeling overwhelmed" card is emotional context. */
    private static boolean isClinicalNeed(IssueNeed need) {
        return need == IssueNeed.OVERWHELMED;
    }

    // ------------------------------------------------------------------ student endpoints

    @Transactional
    public ContextView get(Long studentId, String caseCode) {
        StudentCase studentCase = ownedCase(studentId, caseCode);
        ensureBullets(studentCase); // Covers cases triaged before context capsules existed.
        return view(studentCase, assignedDepartments(studentCase));
    }

    @Transactional
    public ContextView update(Long studentId, String caseCode, UpdateContextRequest request) {
        StudentCase studentCase = caseRepository.findByCaseCodeForUpdate(caseCode)
                .filter(found -> isOwner(found, studentId))
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
        ensureBullets(studentCase);

        Map<Long, ContextBullet> bullets = bulletRepository.findByStudentCase_IdOrderByIdAsc(studentCase.getId()).stream()
                .collect(Collectors.toMap(ContextBullet::getId, Function.identity()));
        Map<String, Department> assigned = assignedDepartmentsByCode(studentCase);

        // Check every change before applying any, so a bad request changes nothing.
        Set<Long> seen = new HashSet<>();
        for (BulletUpdate update : request.bullets()) {
            if (!seen.add(update.bulletId())) {
                throw new IllegalArgumentException("The same bullet was sent twice.");
            }
            ContextBullet bullet = bullets.get(update.bulletId());
            if (bullet == null) {
                throw new IllegalArgumentException("One of those bullets does not belong to this case.");
            }
            if (Boolean.FALSE.equals(update.isClinical()) && bullet.isClinical()) {
                throw new IllegalArgumentException("Clinical protection can't be turned off.");
            }
            if (update.departmentId() != null && !update.departmentId().isBlank()
                    && !assigned.containsKey(update.departmentId().trim())) {
                throw new IllegalArgumentException("Pick one of the departments assigned to your case.");
            }
        }

        for (BulletUpdate update : request.bullets()) {
            ContextBullet bullet = bullets.get(update.bulletId());
            String content = update.content().strip();
            if (content.isEmpty()) {
                throw new IllegalArgumentException("A bullet can't be empty.");
            }
            boolean changed = !content.equals(bullet.getContent());
            bullet.setContent(content);
            if (update.isHidden() != null) {
                bullet.setHidden(update.isHidden());
            }
            // Protection only ever goes up: on request, or because the edited text now mentions health or wellbeing.
            if (Boolean.TRUE.equals(update.isClinical()) || (changed && CLINICAL_TERMS.matcher(content).find())) {
                bullet.setClinical(true);
            }
            String code = update.departmentId() == null ? "" : update.departmentId().trim();
            bullet.setDepartment(code.isEmpty() ? null : assigned.get(code));
        }
        bulletRepository.saveAll(bullets.values());
        return view(studentCase, assigned.values().stream().map(ContextService::toAssigned).toList());
    }

    /** Shows the student exactly what one department would see, so they can check their choices. */
    @Transactional
    public ContextPreviewResponse preview(Long studentId, String caseCode, String departmentCode) {
        StudentCase studentCase = ownedCase(studentId, caseCode);
        ensureBullets(studentCase);

        Department target = departmentRepository.findByCode(departmentCode == null ? "" : departmentCode.trim())
                .filter(Department::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        boolean assigned = assignedDepartmentsByCode(studentCase).containsKey(target.getCode());

        List<String> visible = new ArrayList<>();
        List<WithheldBullet> withheld = new ArrayList<>();
        for (ContextBullet bullet : bulletRepository.findByStudentCase_IdOrderByIdAsc(studentCase.getId())) {
            PrivacyService.Decision decision = privacyService.decide(bullet, target, assigned);
            if (decision.visible()) {
                visible.add(bullet.getContent());
            } else {
                withheld.add(new WithheldBullet(bullet.getId(), decision.reason().name()));
            }
        }
        return new ContextPreviewResponse(toAssigned(target), assigned, visible, withheld);
    }

    // ------------------------------------------------------------------ helpers

    private ContextView view(StudentCase studentCase, List<AssignedDepartment> assigned) {
        List<ContextBulletView> bullets = bulletRepository.findByStudentCase_IdOrderByIdAsc(studentCase.getId()).stream()
                .map(b -> new ContextBulletView(b.getId(), b.getContent(), b.isHidden(), b.isClinical(),
                        b.getDepartment() == null ? null : b.getDepartment().getCode(), b.getUpdatedAt()))
                .toList();
        return new ContextView(studentCase.getCaseCode(), bullets, assigned);
    }

    private List<AssignedDepartment> assignedDepartments(StudentCase studentCase) {
        return assignedDepartmentsByCode(studentCase).values().stream().map(ContextService::toAssigned).toList();
    }

    /**
     * The departments a case is routed to: the ones triage suggested plus any with a live appointment.
     * Only these can ever be shown the case's context.
     */
    private Map<String, Department> assignedDepartmentsByCode(StudentCase studentCase) {
        Map<String, Department> assigned = new LinkedHashMap<>();
        triageRecordRepository.findFirstByStudentCase_IdOrderByIdDesc(studentCase.getId()).ifPresent(triage -> {
            JsonNode result = readJson(triage.getAiResult());
            for (String field : List.of("primaryDepartmentCode", "secondaryDepartmentCode")) {
                Department department = activeDepartment(text(result, field));
                if (department != null) {
                    assigned.put(department.getCode(), department);
                }
            }
        });
        for (Appointment appointment : appointmentRepository.findByStudentCase_IdOrderByIdAsc(studentCase.getId())) {
            if (appointment.getStatus() != AppointmentStatus.CANCELLED) {
                assigned.put(appointment.getDepartment().getCode(), appointment.getDepartment());
            }
        }
        return assigned;
    }

    private StudentCase ownedCase(Long studentId, String caseCode) {
        return caseRepository.findByCaseCode(caseCode)
                .filter(found -> isOwner(found, studentId))
                // Same answer for "no such case" and "someone else's case", so case ids cannot be probed.
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
    }

    private static boolean isOwner(StudentCase studentCase, Long studentId) {
        return studentCase.getStudent() != null && studentCase.getStudent().getId().equals(studentId);
    }

    private Department activeDepartment(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return departmentRepository.findByCode(code.trim()).filter(Department::isActive).orElse(null);
    }

    private static AssignedDepartment toAssigned(Department department) {
        return new AssignedDepartment(department.getCode(), department.getName(), department.isClinical());
    }

    private static IssueNeed need(String code) {
        return code == null ? null : Arrays.stream(IssueNeed.values()).filter(n -> n.getCode().equals(code)).findFirst().orElse(null);
    }

    private static String label(IssueNeed need) {
        return need == null ? "a concern" : "“" + need.getLabel() + "”";
    }

    private JsonNode readJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            throw new IllegalStateException("Stored triage result is not valid JSON", ex);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }
}

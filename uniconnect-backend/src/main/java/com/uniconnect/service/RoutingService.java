package com.uniconnect.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniconnect.config.SupportConfig.SupportProperties;
import com.uniconnect.dto.OnCallGuidance;
import com.uniconnect.dto.ReservationView;
import com.uniconnect.dto.RoutedDepartment;
import com.uniconnect.dto.RoutingPlanResponse;
import com.uniconnect.dto.SlotView;
import com.uniconnect.entity.Appointment;
import com.uniconnect.entity.Department;
import com.uniconnect.entity.StudentCase;
import com.uniconnect.entity.TriageRecord;
import com.uniconnect.enums.AppointmentStatus;
import com.uniconnect.enums.IssueNeed;
import com.uniconnect.enums.NeedRole;
import com.uniconnect.enums.PriorityBadge;
import com.uniconnect.enums.RoutingPath;
import com.uniconnect.enums.SlotStatus;
import com.uniconnect.exception.ConflictException;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.AppointmentSlotRepository;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.TriageRecordRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Decides where a case goes after triage: urgent guidance, a non-blocking "Needs Review", or one or two
 * recommended departments with their open slots. It only reads. Booking lives in AppointmentService.
 */
@Service
public class RoutingService {

    static final int MAX_SLOTS_SHOWN = 20;

    private final CaseService caseService;
    private final TriageRecordRepository triageRecordRepository;
    private final DepartmentRepository departmentRepository;
    private final AppointmentSlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final ObjectMapper objectMapper;
    private final SupportProperties support;

    public RoutingService(CaseService caseService, TriageRecordRepository triageRecordRepository,
                          DepartmentRepository departmentRepository, AppointmentSlotRepository slotRepository,
                          AppointmentRepository appointmentRepository, ObjectMapper objectMapper,
                          SupportProperties support) {
        this.caseService = caseService;
        this.triageRecordRepository = triageRecordRepository;
        this.departmentRepository = departmentRepository;
        this.slotRepository = slotRepository;
        this.appointmentRepository = appointmentRepository;
        this.objectMapper = objectMapper;
        this.support = support;
    }

    @Transactional(readOnly = true)
    public RoutingPlanResponse plan(String accessToken, String caseId) {
        StudentCase studentCase = caseService.requireCase(caseId, accessToken);
        PlanContext context = resolve(studentCase);
        PriorityBadge priority = studentCase.getPriorityBadge();

        return switch (context.path()) {
            case URGENT -> new RoutingPlanResponse(
                    studentCase.getCaseCode(), RoutingPath.URGENT.name(), true, false,
                    priority.name(), priority.getLabel(), context.explanation(),
                    "Your case is marked Urgent Same-Day. Please reach a person first.",
                    onCallGuidance(), List.of());

            case NEEDS_REVIEW -> new RoutingPlanResponse(
                    studentCase.getCaseCode(), RoutingPath.NEEDS_REVIEW.name(), false, true,
                    priority.name(), priority.getLabel(), context.explanation(),
                    "We couldn't match your case to one team automatically, so it is marked Needs Review for a "
                            + "coordinator. You can keep going and follow it on the next screen.",
                    null, List.of());

            case STANDARD -> new RoutingPlanResponse(
                    studentCase.getCaseCode(), RoutingPath.STANDARD.name(), false, false,
                    priority.name(), priority.getLabel(), context.explanation(),
                    "Pick a time for each recommended team, or skip for now. Nothing is reserved until you press Reserve.",
                    null, standardDepartments(studentCase, context));
        };
    }

    private List<RoutedDepartment> standardDepartments(StudentCase studentCase, PlanContext context) {
        Map<NeedRole, Appointment> held = new EnumMap<>(NeedRole.class);
        for (Appointment appointment : appointmentRepository.findByStudentCase_IdOrderByIdAsc(studentCase.getId())) {
            if (AppointmentStatus.ACTIVE.contains(appointment.getStatus())) {
                held.put(appointment.getNeedRole(), appointment);
            }
        }

        LocalDateTime now = LocalDateTime.now();
        List<RoutedDepartment> result = new ArrayList<>();
        for (PlannedDepartment planned : context.departments()) {
            Appointment existing = held.get(planned.role());
            ReservationView reservation = existing == null ? null : Views.reservation(existing);
            List<SlotView> slots = existing != null
                    ? List.<SlotView>of()
                    : slotRepository
                            .findByDepartmentAndStatusAndStartsAtAfterOrderByStartsAtAsc(planned.department(), SlotStatus.AVAILABLE, now)
                            .stream().limit(MAX_SLOTS_SHOWN).map(Views::slot).toList();
            result.add(new RoutedDepartment(
                    planned.role().name(), planned.needId(), planned.needLabel(),
                    Views.department(planned.department()), planned.reason(), reservation, slots));
        }
        return result;
    }

    /** contact is null when ONCALL_COUNSELOR_PHONE is not set. The steps then point to the SOS contacts instead. */
    private OnCallGuidance onCallGuidance() {
        String phone = support.onCallCounselorPhone();
        String contact = phone == null || phone.isBlank() ? null : phone.trim();
        String firstStep = contact != null
                ? "Call the on-call counselor number above and say it is urgent."
                : "Open SOS · Get help now for campus contacts, and ask for the on-call counselor.";
        return new OnCallGuidance(
                "Connect to On-Call Counselor Now",
                "Your case is marked Urgent Same-Day. UniConnect can't place calls, and because you are using it "
                        + "anonymously, nobody can call you back. Please contact the on-call counselor yourself.",
                contact,
                List.of(
                        firstStep,
                        "If you can't get through, contact campus security or your local emergency number.",
                        "Stay with someone you trust until you have spoken to a person.",
                        "You can continue to the Case Tracker afterwards. You do not need an appointment to call."));
    }

    // ------------------------------------------------------------------ plan resolution

    /**
     * Works out the routing path and the recommended departments for a case.
     * Shared with AppointmentService, so booking is checked against exactly what the student was shown.
     */
    PlanContext resolve(StudentCase studentCase) {
        PriorityBadge priority = studentCase.getPriorityBadge();
        TriageRecord latest = triageRecordRepository.findFirstByStudentCase_IdOrderByIdDesc(studentCase.getId()).orElse(null);
        JsonNode ai = latest == null ? null : readJson(latest.getAiResult());
        String explanation = ai == null ? null : text(ai, "explanation");

        // Sticky escalation wins over everything else.
        if (studentCase.isUrgentEscalation()) {
            return new PlanContext(RoutingPath.URGENT, priority, explanation, List.of());
        }
        if (latest == null) {
            throw new ConflictException("Finish the triage questions before choosing appointments.");
        }

        Department primary = findDepartment(text(ai, "primaryDepartmentCode"), studentCase.getPrimaryNeedId());
        if (primary == null) {
            return new PlanContext(RoutingPath.NEEDS_REVIEW, priority, explanation, List.of());
        }

        Department secondary = studentCase.getSecondaryNeedId() == null
                ? null
                : findDepartment(text(ai, "secondaryDepartmentCode"), studentCase.getSecondaryNeedId());
        if (secondary != null && secondary.getId().equals(primary.getId())) {
            secondary = null; // One team cannot be both. Booking it twice would be confusing.
        }

        List<PlannedDepartment> planned = new ArrayList<>();
        planned.add(new PlannedDepartment(NeedRole.PRIMARY, studentCase.getPrimaryNeedId(),
                needLabel(studentCase.getPrimaryNeedId()), primary, primaryReason(studentCase.getPrimaryNeedId(), priority)));
        if (secondary != null) {
            planned.add(new PlannedDepartment(NeedRole.SECONDARY, studentCase.getSecondaryNeedId(),
                    needLabel(studentCase.getSecondaryNeedId()), secondary, secondaryReason(studentCase.getSecondaryNeedId())));
        }
        return new PlanContext(RoutingPath.STANDARD, priority, explanation, planned);
    }

    /** Accepts the triage's department code only if it is a real, active department. Falls back to the need's default. */
    private Department findDepartment(String triageCode, String needId) {
        Department department = lookup(triageCode);
        if (department == null && needId != null) {
            department = lookup(NeedDepartments.codeFor(parseNeed(needId)));
        }
        return department;
    }

    private Department lookup(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return departmentRepository.findByCode(code.trim()).filter(Department::isActive).orElse(null);
    }

    private static IssueNeed parseNeed(String code) {
        return Arrays.stream(IssueNeed.values()).filter(n -> n.getCode().equals(code)).findFirst().orElse(null);
    }

    private static String needLabel(String needId) {
        IssueNeed need = parseNeed(needId);
        return need == null ? needId : need.getLabel();
    }

    private static String primaryReason(String needId, PriorityBadge priority) {
        IssueNeed need = parseNeed(needId);
        String timeline = " Your timeline: " + priority.getLabel() + ".";
        if (need == null || need == IssueNeed.NOT_SURE) {
            return "Matched from the details you shared." + timeline;
        }
        return "Best match for “" + need.getLabel() + "”, which you said affects you most." + timeline;
    }

    private static String secondaryReason(String needId) {
        return "Also relevant to “" + needLabel(needId) + "”, your second concern.";
    }

    private JsonNode readJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            throw new IllegalStateException("Stored triage result is not valid JSON", ex);
        }
    }

    private static String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    // ------------------------------------------------------------------ value types

    record PlannedDepartment(NeedRole role, String needId, String needLabel, Department department, String reason) {
    }

    record PlanContext(RoutingPath path, PriorityBadge priority, String explanation, List<PlannedDepartment> departments) {

        PlannedDepartment forRole(NeedRole role) {
            return departments.stream().filter(d -> d.role() == role).findFirst().orElse(null);
        }
    }
}

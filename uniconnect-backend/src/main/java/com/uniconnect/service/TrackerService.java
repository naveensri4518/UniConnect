package com.uniconnect.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uniconnect.dto.DepartmentRef;
import com.uniconnect.dto.NeedRef;
import com.uniconnect.dto.ReservationView;
import com.uniconnect.dto.StudentCaseView;
import com.uniconnect.dto.TriageSummaryView;
import com.uniconnect.entity.StudentCase;
import com.uniconnect.entity.TriageRecord;
import com.uniconnect.enums.IssueNeed;
import com.uniconnect.exception.ResourceNotFoundException;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.CaseRepository;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.TriageRecordRepository;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Builds the Case Tracker view: a student's cases, each with its triage summary and appointments. */
@Service
public class TrackerService {

    private final CaseRepository caseRepository;
    private final TriageRecordRepository triageRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final DepartmentRepository departmentRepository;
    private final ResolutionService resolutionService;
    private final ObjectMapper objectMapper;

    public TrackerService(CaseRepository caseRepository, TriageRecordRepository triageRecordRepository,
                          AppointmentRepository appointmentRepository, DepartmentRepository departmentRepository,
                          ResolutionService resolutionService, ObjectMapper objectMapper) {
        this.caseRepository = caseRepository;
        this.triageRecordRepository = triageRecordRepository;
        this.appointmentRepository = appointmentRepository;
        this.departmentRepository = departmentRepository;
        this.resolutionService = resolutionService;
        this.objectMapper = objectMapper;
    }

    /** One case, if the student owns it. Anyone else gets "not found". */
    @Transactional(readOnly = true)
    public StudentCaseView viewFor(Long studentId, String caseCode) {
        return caseRepository.findByCaseCode(caseCode)
                .filter(found -> found.getStudent() != null && found.getStudent().getId().equals(studentId))
                .map(this::toView)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
    }

    /** All cases linked to this student, newest first. */
    @Transactional(readOnly = true)
    public List<StudentCaseView> casesFor(Long studentId) {
        return caseRepository.findByStudent_IdOrderByIdDesc(studentId).stream().map(this::toView).toList();
    }

    private StudentCaseView toView(StudentCase studentCase) {
        List<ReservationView> appointments = appointmentRepository
                .findByStudentCase_IdOrderByIdAsc(studentCase.getId()).stream()
                .map(Views::reservation)
                .toList();
        TriageSummaryView triage = triageRecordRepository
                .findFirstByStudentCase_IdOrderByIdDesc(studentCase.getId())
                .map(this::toTriageView)
                .orElse(null);

        return new StudentCaseView(
                studentCase.getCaseCode(),
                studentCase.isAnonymous(),
                studentCase.getPriorityBadge().name(),
                studentCase.getPriorityBadge().getLabel(),
                studentCase.isUrgentEscalation(),
                studentCase.getResolutionStatus().name(),
                needRef(studentCase.getPrimaryNeedId()),
                needRef(studentCase.getSecondaryNeedId()),
                studentCase.getSelectedNeeds().stream().map(TrackerService::needRef).toList(),
                studentCase.getStudentNote(),
                triage,
                appointments,
                studentCase.getCreatedAt(),
                resolutionService.isEligible(studentCase),
                studentCase.isEscalatedToTier2(),
                studentCase.isSimulated24hElapsed(),
                resolutionService.viewFor(studentCase));
    }

    private TriageSummaryView toTriageView(TriageRecord record) {
        JsonNode result = readJson(record.getAiResult());
        return new TriageSummaryView(
                text(result, "explanation"),
                text(result, "source"),
                result.path("needsReview").asBoolean(false),
                department(text(result, "primaryDepartmentCode")),
                department(text(result, "secondaryDepartmentCode")),
                record.getCreatedAt());
    }

    private DepartmentRef department(String code) {
        if (code == null) {
            return null;
        }
        return departmentRepository.findByCode(code)
                .map(d -> new DepartmentRef(d.getCode(), d.getName()))
                .orElse(null);
    }

    private static NeedRef needRef(String needId) {
        if (needId == null) {
            return null;
        }
        return Arrays.stream(IssueNeed.values())
                .filter(n -> n.getCode().equals(needId))
                .findFirst()
                .map(n -> new NeedRef(n.getCode(), n.getLabel()))
                .orElse(new NeedRef(needId, needId));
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

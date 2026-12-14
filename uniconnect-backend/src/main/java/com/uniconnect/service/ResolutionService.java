package com.uniconnect.service;

import com.uniconnect.config.SupportConfig.SupportProperties;
import com.uniconnect.dto.ResolutionRequest;
import com.uniconnect.dto.ResolutionResponse;
import com.uniconnect.dto.ResolutionView;
import com.uniconnect.dto.Tier2EscalationDetails;
import com.uniconnect.entity.Appointment;
import com.uniconnect.entity.ResolutionRecord;
import com.uniconnect.entity.StudentCase;
import com.uniconnect.enums.AppointmentStatus;
import com.uniconnect.enums.ResolutionOutcome;
import com.uniconnect.enums.ResolutionStatus;
import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.ResourceNotFoundException;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.CaseRepository;
import com.uniconnect.repository.ResolutionRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The post-appointment check-in.
 *
 * A case is eligible when it has at least one appointment that is not cancelled, every such appointment is COMPLETED,
 * at least 24 hours have passed since the latest completion (or the demo skip was used), and no check-in has been
 * submitted yet. A case gets exactly one check-in. The case row is locked while it is saved, and a unique index on
 * resolution_records.case_id backs that up in the database.
 */
@Service
public class ResolutionService {

    static final Duration WAIT = Duration.ofHours(24);

    private final CaseService caseService;
    private final CaseRepository caseRepository;
    private final AppointmentRepository appointmentRepository;
    private final ResolutionRepository resolutionRepository;
    private final SupportProperties support;
    private final boolean demoControlsEnabled;

    public ResolutionService(CaseService caseService, CaseRepository caseRepository,
                             AppointmentRepository appointmentRepository, ResolutionRepository resolutionRepository,
                             SupportProperties support,
                             @Value("${app.demo.controls-enabled:true}") boolean demoControlsEnabled) {
        this.caseService = caseService;
        this.caseRepository = caseRepository;
        this.appointmentRepository = appointmentRepository;
        this.resolutionRepository = resolutionRepository;
        this.support = support;
        this.demoControlsEnabled = demoControlsEnabled;
    }

    /** Whether the check-in is open for this case right now. Call inside a transaction. */
    public boolean isEligible(StudentCase studentCase) {
        if (resolutionRepository.existsByStudentCase_Id(studentCase.getId())) {
            return false;
        }
        List<Appointment> live = liveAppointments(studentCase);
        if (live.isEmpty() || live.stream().anyMatch(a -> a.getStatus() != AppointmentStatus.COMPLETED)) {
            return false;
        }
        if (studentCase.isSimulated24hElapsed()) {
            return true;
        }
        LocalDateTime latest = live.stream()
                .map(Appointment::getCompletedAt)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
        return latest != null && !latest.plus(WAIT).isAfter(LocalDateTime.now());
    }

    /** Demo only: pretends 24 hours have passed. Allowed only once every live appointment is completed. */
    @Transactional
    public void simulate24hElapsed(Long studentId, String caseCode) {
        requireDemoControls();
        StudentCase studentCase = caseService.requireOwnedCaseForUpdate(studentId, caseCode);

        if (resolutionRepository.existsByStudentCase_Id(studentCase.getId())) {
            throw new ConflictException("This case already has a check-in.");
        }
        List<Appointment> live = liveAppointments(studentCase);
        if (live.isEmpty() || live.stream().anyMatch(a -> a.getStatus() != AppointmentStatus.COMPLETED)) {
            throw new ConflictException("Mark all of your appointments completed first.");
        }
        studentCase.setSimulated24hElapsed(true);
        caseRepository.save(studentCase);
    }

    @Transactional
    public ResolutionResponse submit(Long studentId, String caseCode, ResolutionRequest request) {
        StudentCase studentCase = caseService.requireOwnedCaseForUpdate(studentId, caseCode);

        if (resolutionRepository.existsByStudentCase_Id(studentCase.getId())) {
            throw new ConflictException("A check-in was already submitted for this case.");
        }
        if (!isEligible(studentCase)) {
            throw new ConflictException("The check-in opens once all your appointments are completed and 24 hours have passed.");
        }

        boolean stillStuck = request.outcome() == ResolutionOutcome.STILL_STUCK;
        String feedback = request.feedback() == null ? "" : request.feedback().strip();

        ResolutionRecord record = new ResolutionRecord();
        record.setStudentCase(studentCase);
        record.setResolutionStatus(request.outcome());
        record.setStudentFeedback(feedback.isEmpty() ? null : feedback);
        record.setEscalatedToTier2(stillStuck);
        try {
            record = resolutionRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("A check-in was already submitted for this case.");
        }

        studentCase.setResolutionStatus(stillStuck ? ResolutionStatus.STILL_STUCK : ResolutionStatus.RESOLVED);
        studentCase.setEscalatedToTier2(stillStuck);
        caseRepository.save(studentCase);

        return new ResolutionResponse(
                studentCase.getCaseCode(),
                stillStuck
                        ? "Thanks for telling us. Your case is now marked for Tier-2 review."
                        : "Glad you got the help you needed. Your case is marked resolved.",
                toView(record, studentCase));
    }

    /** The submitted check-in for a case, or null if there is none yet. */
    public ResolutionView viewFor(StudentCase studentCase) {
        return resolutionRepository.findByStudentCase_Id(studentCase.getId())
                .map(record -> toView(record, studentCase))
                .orElse(null);
    }

    private ResolutionView toView(ResolutionRecord record, StudentCase studentCase) {
        return new ResolutionView(
                record.getResolutionStatus().name(),
                record.getStudentFeedback(),
                record.isEscalatedToTier2(),
                record.getSubmittedAt(),
                record.isEscalatedToTier2() ? tier2Details(studentCase.getCaseCode()) : null);
    }

    private Tier2EscalationDetails tier2Details(String caseCode) {
        // contact is null when TIER2_COORDINATOR_CONTACT is not set. The text then points to Student Services instead.
        String configured = support.tier2CoordinatorContact();
        String contact = configured == null || configured.isBlank() ? null : configured.trim();
        String reachOut = contact != null
                ? "please reach out using the contact below."
                : "please ask Student Services to connect you with the Senior Case Coordinator.";
        String firstStep = contact != null
                ? "Contact the Senior Case Coordinator and say that case " + caseCode + " has been escalated to Tier 2."
                : "Ask Student Services for the Senior Case Coordinator, and say that case " + caseCode + " has been escalated to Tier 2.";
        return new Tier2EscalationDetails(
                "TIER_2",
                "Senior Case Coordinator",
                "ESCALATED",
                "Your case is marked for Tier-2 review by a Senior Case Coordinator, because the first round of help "
                        + "did not solve it. UniConnect records this on your case but does not message the coordinator "
                        + "for you yet, so " + reachOut,
                contact,
                List.of(
                        firstStep,
                        "Tell them what you tried and what is still unresolved. Your triage summary and appointments are saved on this case.",
                        "If you need help right now, use the SOS · Get help now button."));
    }

    private List<Appointment> liveAppointments(StudentCase studentCase) {
        return appointmentRepository.findByStudentCase_IdOrderByIdAsc(studentCase.getId()).stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED)
                .toList();
    }

    private void requireDemoControls() {
        if (!demoControlsEnabled) {
            throw new ResourceNotFoundException("That endpoint does not exist.");
        }
    }
}

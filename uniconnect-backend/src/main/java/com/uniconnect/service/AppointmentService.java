package com.uniconnect.service;

import com.uniconnect.dto.AvailableSlotsResponse;
import com.uniconnect.dto.ReservationSummary;
import com.uniconnect.dto.ReservationView;
import com.uniconnect.dto.ReserveRequest;
import com.uniconnect.dto.SlotSelection;
import com.uniconnect.entity.Appointment;
import com.uniconnect.entity.AppointmentSlot;
import com.uniconnect.entity.Department;
import com.uniconnect.entity.StudentCase;
import com.uniconnect.enums.AppointmentStatus;
import com.uniconnect.enums.NeedRole;
import com.uniconnect.enums.RoutingPath;
import com.uniconnect.enums.SlotStatus;
import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.ResourceNotFoundException;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.AppointmentSlotRepository;
import com.uniconnect.repository.DepartmentRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lists open slots and reserves them.
 *
 * Reserving is safe against double-booking because it is one transaction that:
 *  1. locks the case row, so two requests for the same case run one after the other;
 *  2. locks the chosen slot rows (SELECT ... FOR UPDATE) in id order, so two cases cannot both take a slot;
 *  3. re-checks every rule after the locks are held, and only then writes.
 * Any failed check throws, which rolls everything back. Nothing is half-reserved.
 */
@Service
public class AppointmentService {

    private final CaseService caseService;
    private final RoutingService routingService;
    private final DepartmentRepository departmentRepository;
    private final AppointmentSlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final boolean demoControlsEnabled;

    public AppointmentService(CaseService caseService, RoutingService routingService,
                              DepartmentRepository departmentRepository, AppointmentSlotRepository slotRepository,
                              AppointmentRepository appointmentRepository,
                              @Value("${app.demo.controls-enabled:true}") boolean demoControlsEnabled) {
        this.caseService = caseService;
        this.routingService = routingService;
        this.departmentRepository = departmentRepository;
        this.slotRepository = slotRepository;
        this.appointmentRepository = appointmentRepository;
        this.demoControlsEnabled = demoControlsEnabled;
    }

    @Transactional(readOnly = true)
    public AvailableSlotsResponse available(String departmentCode) {
        Department department = departmentRepository.findByCode(departmentCode == null ? "" : departmentCode.trim())
                .filter(Department::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        var slots = slotRepository
                .findByDepartmentAndStatusAndStartsAtAfterOrderByStartsAtAsc(department, SlotStatus.AVAILABLE, LocalDateTime.now())
                .stream().limit(RoutingService.MAX_SLOTS_SHOWN).map(Views::slot).toList();
        return new AvailableSlotsResponse(Views.department(department), slots);
    }

    /**
     * Moves a RESERVED appointment to CONFIRMED. Only the student who owns the case can do it.
     * The row is locked, so a double click cannot confirm twice. Someone else's appointment looks like
     * a missing one, so appointment ids cannot be probed.
     */
    @Transactional
    public ReservationView confirm(Long studentId, String appointmentId) {
        Appointment appointment = ownedAppointmentForUpdate(studentId, appointmentId);

        if (appointment.getStatus() != AppointmentStatus.RESERVED) {
            throw new ConflictException("Only a reserved appointment can be confirmed. This one is "
                    + appointment.getStatus().name().toLowerCase() + ".");
        }
        if (!appointment.getSlot().getStartsAt().isAfter(LocalDateTime.now())) {
            throw new ConflictException("That time has already passed, so it can't be confirmed.");
        }

        appointment.setStatus(AppointmentStatus.CONFIRMED);
        return Views.reservation(appointment);
    }

    /**
     * Demo control: marks a CONFIRMED appointment COMPLETED and records when. In a real deployment the department
     * would do this after the visit, so it is switched off with DEMO_CONTROLS_ENABLED=false (the endpoint then answers 404).
     * Only the student who owns the case can use it.
     */
    @Transactional
    public ReservationView complete(Long studentId, String appointmentId) {
        if (!demoControlsEnabled) {
            throw new ResourceNotFoundException("That endpoint does not exist.");
        }
        Appointment appointment = ownedAppointmentForUpdate(studentId, appointmentId);

        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new ConflictException("Only a confirmed appointment can be marked completed. This one is "
                    + appointment.getStatus().name().toLowerCase() + ".");
        }
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setCompletedAt(LocalDateTime.now());
        return Views.reservation(appointment);
    }

    /** Loads an appointment and locks it. Someone else's appointment looks the same as a missing one. */
    private Appointment ownedAppointmentForUpdate(Long studentId, String appointmentId) {
        Long rowId = Views.parseAppointmentId(appointmentId);
        return appointmentRepository.findByIdForUpdate(rowId)
                .filter(found -> found.getStudentCase().getStudent() != null
                        && found.getStudentCase().getStudent().getId().equals(studentId))
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
    }

    @Transactional
    public ReservationSummary reserve(String accessToken, ReserveRequest request) {
        // 1. Lock the case row. Also checks the access token.
        StudentCase studentCase = caseService.requireCaseForUpdate(request.caseId(), accessToken);

        // 2. Read the request. Malformed or repeated input is a 400.
        Map<NeedRole, Long> slotIdByRole = new EnumMap<>(NeedRole.class);
        Set<Long> seenSlotIds = new HashSet<>();
        for (SlotSelection selection : request.selectedSlots()) {
            NeedRole role = NeedRole.parse(selection.needRole());
            Long slotId = SlotIds.parse(selection.slotId());
            if (!seenSlotIds.add(slotId)) {
                throw new IllegalArgumentException("The same time slot was selected more than once.");
            }
            if (slotIdByRole.put(role, slotId) != null) {
                throw new IllegalArgumentException("Choose only one time slot for each of primary and secondary.");
            }
        }

        // 3. Only cases routed to specific departments can book, and only with those departments.
        RoutingService.PlanContext plan = routingService.resolve(studentCase);
        if (plan.path() != RoutingPath.STANDARD) {
            throw new ConflictException(plan.path() == RoutingPath.URGENT
                    ? "This case is escalated. Please use the on-call counselor guidance instead of booking."
                    : "This case is marked Needs Review, so there are no departments to book yet.");
        }
        for (NeedRole role : slotIdByRole.keySet()) {
            if (plan.forRole(role) == null) {
                throw new IllegalArgumentException("There is no recommended department for the " + role.name().toLowerCase() + " need.");
            }
            if (appointmentRepository.existsByStudentCase_IdAndNeedRoleAndStatusIn(studentCase.getId(), role, AppointmentStatus.ACTIVE)) {
                throw new ConflictException("You already have a " + role.name().toLowerCase() + " appointment reserved.");
            }
        }

        // 4. Lock the slot rows, always in id order, then check each one under the lock.
        List<AppointmentSlot> lockedSlots = slotRepository.lockAllByIdIn(slotIdByRole.values());
        if (lockedSlots.size() != slotIdByRole.size()) {
            throw new IllegalArgumentException("One of the selected time slots does not exist.");
        }
        Map<Long, AppointmentSlot> slotsById = lockedSlots.stream().collect(Collectors.toMap(AppointmentSlot::getId, Function.identity()));

        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<NeedRole, Long> entry : slotIdByRole.entrySet()) {
            AppointmentSlot slot = slotsById.get(entry.getValue());
            Department expected = plan.forRole(entry.getKey()).department();
            if (!slot.getDepartment().getId().equals(expected.getId())) {
                throw new IllegalArgumentException("That time slot belongs to a different department than the one recommended for your "
                        + entry.getKey().name().toLowerCase() + " need.");
            }
            if (slot.getStatus() != SlotStatus.AVAILABLE
                    || appointmentRepository.existsBySlot_IdAndStatusIn(slot.getId(), AppointmentStatus.ACTIVE)) {
                throw new ConflictException("That time was just taken. Please choose another.");
            }
            if (!slot.getStartsAt().isAfter(now)) {
                throw new ConflictException("That time has already passed. Please choose another.");
            }
        }

        // 5. Everything checks out under the locks. Write.
        List<ReservationView> created = new ArrayList<>();
        for (NeedRole role : List.of(NeedRole.PRIMARY, NeedRole.SECONDARY)) {
            Long slotId = slotIdByRole.get(role);
            if (slotId == null) {
                continue;
            }
            AppointmentSlot slot = slotsById.get(slotId);
            slot.setStatus(SlotStatus.RESERVED);

            Appointment appointment = new Appointment();
            appointment.setStudentCase(studentCase);
            appointment.setDepartment(slot.getDepartment());
            appointment.setSlot(slot);
            appointment.setNeedRole(role);
            appointment.setAppointmentDate(slot.getStartsAt().toLocalDate());
            appointment.setTimeWindow(Views.timeWindow(slot.getStartsAt(), slot.getEndsAt()));
            appointment.setStatus(AppointmentStatus.RESERVED);
            created.add(Views.reservation(appointmentRepository.save(appointment)));
        }

        return new ReservationSummary(
                studentCase.getCaseCode(),
                "Your time is reserved. It is not confirmed until the department confirms it.",
                created);
    }
}

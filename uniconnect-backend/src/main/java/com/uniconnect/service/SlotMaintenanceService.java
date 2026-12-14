package com.uniconnect.service;

import com.uniconnect.entity.AppointmentSlot;
import com.uniconnect.entity.Department;
import com.uniconnect.repository.AppointmentSlotRepository;
import com.uniconnect.repository.DepartmentRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps a rolling window of future slots for every active department, counted from today's date.
 * Runs at startup (via DataSeeder) and again every night, so a long-running server never runs out.
 * It only adds missing slots. It never changes or removes existing ones, so reserved slots are safe.
 */
@Service
public class SlotMaintenanceService {

    private static final Logger log = LoggerFactory.getLogger(SlotMaintenanceService.class);

    /** Slots exist for tomorrow and the following (SLOT_DAYS - 1) days. */
    static final int SLOT_DAYS = 7;
    static final int[] SLOT_START_HOURS = {10, 14};
    static final int SLOT_MINUTES = 45;

    private final DepartmentRepository departmentRepository;
    private final AppointmentSlotRepository slotRepository;

    public SlotMaintenanceService(DepartmentRepository departmentRepository, AppointmentSlotRepository slotRepository) {
        this.departmentRepository = departmentRepository;
        this.slotRepository = slotRepository;
    }

    /** Runs every night at 00:10 server time. */
    @Scheduled(cron = "0 10 0 * * *")
    @Transactional // The scheduler calls through the proxy, so this wraps the whole top-up in one transaction.
    public void nightlyTopUp() {
        int created = ensureFutureSlots();
        log.info("Nightly slot top-up created {} slot(s).", created);
    }

    /** Adds any missing slots for the next SLOT_DAYS days. Returns how many were created. */
    @Transactional
    public int ensureFutureSlots() {
        LocalDate firstDay = LocalDate.now().plusDays(1);
        LocalDateTime windowStart = firstDay.atStartOfDay();
        LocalDateTime windowEnd = firstDay.plusDays(SLOT_DAYS).atStartOfDay();

        int created = 0;
        for (Department department : departmentRepository.findByActiveTrueOrderByNameAsc()) {
            List<AppointmentSlot> existing = slotRepository.findByDepartmentAndStartsAtBetween(department, windowStart, windowEnd);
            Set<LocalDateTime> taken = new HashSet<>();
            existing.forEach(slot -> taken.add(slot.getStartsAt()));

            for (int dayOffset = 0; dayOffset < SLOT_DAYS; dayOffset++) {
                for (int hour : SLOT_START_HOURS) {
                    LocalDateTime start = firstDay.plusDays(dayOffset).atTime(hour, 0);
                    if (taken.contains(start)) {
                        continue;
                    }
                    AppointmentSlot slot = new AppointmentSlot();
                    slot.setDepartment(department);
                    slot.setStartsAt(start);
                    slot.setEndsAt(start.plusMinutes(SLOT_MINUTES));
                    slotRepository.save(slot);
                    created++;
                }
            }
        }
        return created;
    }
}

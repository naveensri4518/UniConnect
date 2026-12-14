package com.uniconnect.dto;

import java.time.LocalDateTime;

/**
 * An appointment a case holds. status moves RESERVED, then CONFIRMED, then COMPLETED.
 * completedAt is set only once it is COMPLETED.
 */
public record ReservationView(
        String appointmentId,
        String needRole,
        String status,
        DepartmentDetails department,
        String slotId,
        String date,
        String timeWindow,
        LocalDateTime completedAt) {
}

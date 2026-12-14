package com.uniconnect.dto;

import java.util.List;

/**
 * One recommended department. needRole is PRIMARY or SECONDARY.
 * reservation is set when the case already holds an appointment for this role. Then slots is empty.
 */
public record RoutedDepartment(
        String needRole,
        String needId,
        String needLabel,
        DepartmentDetails department,
        String reason,
        ReservationView reservation,
        List<SlotView> slots) {
}

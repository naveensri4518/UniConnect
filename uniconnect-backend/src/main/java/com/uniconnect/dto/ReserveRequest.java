package com.uniconnect.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body for POST /api/appointments/reserve. At most one slot per role, so at most two in total. */
public record ReserveRequest(
        @NotBlank(message = "caseId is required.") String caseId,

        @NotEmpty(message = "Choose at least one time slot.")
        @Size(max = 2, message = "You can reserve at most two time slots (primary and secondary).")
        List<@Valid SlotSelection> selectedSlots) {
}

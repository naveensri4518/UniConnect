package com.uniconnect.dto;

import jakarta.validation.constraints.NotBlank;

/** One chosen slot. needRole is "primary" or "secondary" (any letter case). */
public record SlotSelection(
        @NotBlank(message = "slotId is required.") String slotId,
        @NotBlank(message = "needRole is required.") String needRole) {
}

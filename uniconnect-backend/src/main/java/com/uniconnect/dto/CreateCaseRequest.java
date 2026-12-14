package com.uniconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body for POST /api/cases. "needs" holds the ids of the selected check-in cards. */
public record CreateCaseRequest(
        @NotNull(message = "Choose at least one card.")
        @NotEmpty(message = "Choose at least one card.")
        @Size(max = 8, message = "You can choose up to 8 cards.")
        List<@NotBlank(message = "Each card must have an id.") String> needs) {
}

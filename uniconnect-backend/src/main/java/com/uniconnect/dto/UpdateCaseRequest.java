package com.uniconnect.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body for PATCH /api/cases/{caseId}. An empty string clears the note. */
public record UpdateCaseRequest(
        @NotNull(message = "studentNote is required.")
        @Size(max = 500, message = "Keep the note under 500 characters.")
        String studentNote) {
}

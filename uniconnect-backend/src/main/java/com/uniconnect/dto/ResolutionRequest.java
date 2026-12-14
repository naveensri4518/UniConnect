package com.uniconnect.dto;

import com.uniconnect.enums.ResolutionOutcome;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body for POST /api/cases/{caseId}/resolution. outcome is RESOLVED or STILL_STUCK. feedback is optional. */
public record ResolutionRequest(
        @NotNull(message = "Choose Resolved or Still stuck.") ResolutionOutcome outcome,
        @Size(max = 1000, message = "Keep feedback under 1000 characters.") String feedback) {
}

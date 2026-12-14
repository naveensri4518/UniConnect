package com.uniconnect.dto;

import com.uniconnect.enums.PriorityBadge;
import com.uniconnect.enums.SafetyResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body for POST /api/triage/assess. The case access token goes in the X-Case-Token header. */
public record TriageAssessRequest(
        @NotBlank(message = "caseId is required.")
        String caseId,

        @NotNull(message = "Answer the safety question.")
        SafetyResponse safetyResponse,

        @NotBlank(message = "Pick the card that affects you most.")
        String primaryCardId,

        @Size(max = 1000, message = "Keep extra details under 1000 characters.")
        String additionalDetails,

        @NotNull(message = "Choose how soon you need support.")
        PriorityBadge urgencyResponse) {
}

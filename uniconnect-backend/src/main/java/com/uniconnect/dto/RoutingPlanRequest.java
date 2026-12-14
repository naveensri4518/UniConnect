package com.uniconnect.dto;

import jakarta.validation.constraints.NotBlank;

/** Body for POST /api/routing/plan. The access token goes in the X-Case-Token header. */
public record RoutingPlanRequest(@NotBlank(message = "caseId is required.") String caseId) {
}

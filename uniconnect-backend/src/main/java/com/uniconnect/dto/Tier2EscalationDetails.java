package com.uniconnect.dto;

import java.util.List;

/**
 * What happens after "Still stuck". contact comes from TIER2_COORDINATOR_CONTACT, or a clear placeholder when unset.
 * UniConnect records the escalation on the case. It does not message the coordinator, and the text says so.
 */
public record Tier2EscalationDetails(
        String level,
        String coordinatorRole,
        String status,
        String message,
        String contact,
        List<String> nextSteps) {
}

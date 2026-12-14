package com.uniconnect.dto;

import java.time.LocalDateTime;

/** A submitted check-in. tier2 is set only when the outcome was STILL_STUCK. */
public record ResolutionView(
        String outcome,
        String feedback,
        boolean escalatedToTier2,
        LocalDateTime submittedAt,
        Tier2EscalationDetails tier2) {
}

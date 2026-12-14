package com.uniconnect.enums;

/** Where a case stands. STILL_STUCK is set when the student says the help did not solve it, which also escalates to Tier 2. */
public enum ResolutionStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    STILL_STUCK
}

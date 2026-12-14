package com.uniconnect.enums;

/** Which branch of routing a case falls into. */
public enum RoutingPath {
    /** The case is escalated. Show on-call counselor guidance, not standard booking. */
    URGENT,
    /** No single department matched. The student can still continue. */
    NEEDS_REVIEW,
    /** One or two departments matched, each with open time slots. */
    STANDARD
}

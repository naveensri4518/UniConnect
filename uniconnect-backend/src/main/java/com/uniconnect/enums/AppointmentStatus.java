package com.uniconnect.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle of an appointment: AVAILABLE, RESERVED, CONFIRMED, COMPLETED, with CANCELLED as an exit.
 * Appointment rows start at RESERVED. AVAILABLE exists so the same vocabulary can describe an open slot.
 */
public enum AppointmentStatus {
    AVAILABLE,
    RESERVED,
    CONFIRMED,
    COMPLETED,
    CANCELLED;

    /** Statuses that hold a slot or a role for a case. COMPLETED and CANCELLED do not. */
    public static final Set<AppointmentStatus> ACTIVE = EnumSet.of(RESERVED, CONFIRMED);
}

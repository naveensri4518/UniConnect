package com.uniconnect.dto;

import java.util.List;

/** Returned after a successful reservation. The new appointments have status RESERVED. */
public record ReservationSummary(String caseId, String message, List<ReservationView> appointments) {
}

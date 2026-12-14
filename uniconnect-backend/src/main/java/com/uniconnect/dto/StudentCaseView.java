package com.uniconnect.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * One of a student's cases with its triage summary and appointments. Returned by GET /api/cases/student/me.
 * resolutionEligible is true only when every live appointment is COMPLETED, 24 hours have passed since the latest
 * one (or the demo skip was used), and no check-in has been submitted yet. resolution is set once it has.
 */
public record StudentCaseView(
        String caseId,
        boolean isAnonymous,
        String priorityBadge,
        String priorityLabel,
        boolean urgentEscalation,
        String resolutionStatus,
        NeedRef primaryNeed,
        NeedRef secondaryNeed,
        List<NeedRef> selectedNeeds,
        String studentNote,
        TriageSummaryView triage,
        List<ReservationView> appointments,
        LocalDateTime createdAt,
        boolean resolutionEligible,
        boolean escalatedToTier2,
        boolean simulated24hElapsed,
        ResolutionView resolution) {
}

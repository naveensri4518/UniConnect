package com.uniconnect.dto;

import java.util.List;

/**
 * Where a case goes next. path is URGENT, NEEDS_REVIEW, or STANDARD.
 * Only STANDARD has departments to book. The other two never block the student from continuing.
 */
public record RoutingPlanResponse(
        String caseId,
        String path,
        boolean urgentCallbackRequired,
        boolean needsReview,
        String priorityBadge,
        String priorityLabel,
        String triageExplanation,
        String message,
        OnCallGuidance onCallGuidance,
        List<RoutedDepartment> departments) {
}

package com.uniconnect.dto;

import java.time.LocalDateTime;

/**
 * Result of a triage assessment.
 * source is one of GEMINI, MOCK, MOCK_FALLBACK (Gemini failed), or SAFETY_BYPASS.
 */
public record TriageAssessResponse(
        String caseId,
        String source,
        boolean urgentEscalation,
        boolean needsReview,
        String priorityBadge,
        String priorityLabel,
        String primaryNeedId,
        String primaryNeedLabel,
        String secondaryNeedId,
        String secondaryNeedLabel,
        DepartmentRef primaryDepartment,
        DepartmentRef secondaryDepartment,
        String explanation,
        HumanSupportGuidance humanSupport,
        LocalDateTime createdAt) {
}

package com.uniconnect.dto;

import java.time.LocalDateTime;

/** The latest triage result for a case, as shown in the tracker. */
public record TriageSummaryView(
        String explanation,
        String source,
        boolean needsReview,
        DepartmentRef primaryDepartment,
        DepartmentRef secondaryDepartment,
        LocalDateTime assessedAt) {
}

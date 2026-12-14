package com.uniconnect.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CaseResponse(
        String caseId,
        boolean isAnonymous,
        List<String> selectedNeeds,
        String primaryNeedId,
        String secondaryNeedId,
        String priorityBadge,
        boolean urgentEscalation,
        String resolutionStatus,
        LocalDateTime createdAt,
        String studentNote) {
}

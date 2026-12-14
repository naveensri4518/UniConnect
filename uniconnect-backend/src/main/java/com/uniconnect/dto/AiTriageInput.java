package com.uniconnect.dto;

import com.uniconnect.enums.PriorityBadge;
import java.util.List;

/** What the AI provider sees. It never includes the case id, access token, or any student identity. */
public record AiTriageInput(
        List<String> selectedNeedIds,
        String primaryCardId,
        String description,
        PriorityBadge studentUrgency,
        List<DepartmentRef> departments) {
}

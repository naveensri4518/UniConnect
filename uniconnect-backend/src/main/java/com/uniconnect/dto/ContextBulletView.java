package com.uniconnect.dto;

import java.time.LocalDateTime;

/** One context bullet as the owning student sees it. departmentId is a department code, or null for "all assigned departments". */
public record ContextBulletView(
        Long bulletId,
        String content,
        boolean isHidden,
        boolean isClinical,
        String departmentId,
        LocalDateTime updatedAt) {
}

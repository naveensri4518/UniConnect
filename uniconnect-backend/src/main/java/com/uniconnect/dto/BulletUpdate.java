package com.uniconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * One bullet's new state. This replaces the bullet's text, visibility, and sharing, so send all of them.
 * departmentId is a department code, or null/empty to share with every assigned department.
 * isClinical may be sent as true to add protection. Sending false for a clinical bullet is rejected.
 */
public record BulletUpdate(
        @NotNull(message = "bulletId is required.") Long bulletId,
        @NotBlank(message = "A bullet can't be empty.") @Size(max = 300, message = "Keep each bullet under 300 characters.") String content,
        Boolean isHidden,
        Boolean isClinical,
        String departmentId) {
}

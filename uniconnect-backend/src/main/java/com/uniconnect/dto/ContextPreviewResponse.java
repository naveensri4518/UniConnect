package com.uniconnect.dto;

import java.util.List;

/** Exactly what one department would be shown for a case, plus what was held back and why. */
public record ContextPreviewResponse(
        AssignedDepartment department,
        boolean assigned,
        List<String> visibleBullets,
        List<WithheldBullet> withheld) {
}

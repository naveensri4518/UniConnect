package com.uniconnect.dto;

/**
 * A bullet a department would NOT be shown, with the reason. The text is deliberately left out.
 * reason is HIDDEN, CLINICAL_PROTECTED, OTHER_DEPARTMENT, or DEPARTMENT_NOT_ASSIGNED.
 */
public record WithheldBullet(Long bulletId, String reason) {
}

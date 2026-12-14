package com.uniconnect.dto;

/**
 * Returned once, on case creation. accessToken must be sent back in the X-Case-Token header
 * to read the case. It is not shown again.
 */
public record CaseCreatedResponse(String caseId, String accessToken, CaseResponse details) {
}

package com.uniconnect.dto;

/** Returned after the check-in is submitted. */
public record ResolutionResponse(String caseId, String message, ResolutionView resolution) {
}

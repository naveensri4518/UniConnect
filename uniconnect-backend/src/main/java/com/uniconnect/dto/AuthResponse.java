package com.uniconnect.dto;

/** Returned by register and login. Send token as "Authorization: Bearer <token>". caseLink is null when no case was offered. */
public record AuthResponse(String token, String tokenType, long expiresInSeconds, StudentProfile student,
                           CaseLinkResult caseLink) {
}

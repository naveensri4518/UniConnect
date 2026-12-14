package com.uniconnect.security;

/** The signed-in student, as stored in the Spring Security context. Injected with @AuthenticationPrincipal. */
public record AuthenticatedStudent(Long id, String studentId) {
}

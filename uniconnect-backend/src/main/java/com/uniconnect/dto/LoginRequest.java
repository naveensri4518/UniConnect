package com.uniconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body for POST /api/auth/login. Send studentId or email (one is enough) plus the password.
 * caseId is optional. With an X-Case-Token header it links that anonymous case right after sign-in.
 */
public record LoginRequest(
        @Size(max = 160, message = "Student ID is too long.") String studentId,
        @Size(max = 160, message = "Email is too long.") String email,

        @NotBlank(message = "Password is required.")
        @Size(max = 72, message = "Password is too long.")
        String password,

        String caseId) {

    /** The value to look the student up by: Student ID first, otherwise email. Null when neither is given. */
    public String identifier() {
        if (studentId != null && !studentId.isBlank()) {
            return studentId.trim();
        }
        if (email != null && !email.isBlank()) {
            return email.trim();
        }
        return null;
    }
}

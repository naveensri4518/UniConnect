package com.uniconnect.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body for POST /api/auth/register.
 * caseId is optional. With an X-Case-Token header it links that anonymous case to the new account.
 * Passwords are limited to 72 characters because BCrypt ignores anything past that.
 */
public record RegisterRequest(
        @NotBlank(message = "Student ID is required.")
        @Pattern(regexp = "^[A-Za-z0-9]{4,20}$", message = "Student ID must be 4 to 20 letters or digits.")
        String studentId,

        @NotBlank(message = "Name is required.")
        @Size(min = 2, max = 120, message = "Name must be 2 to 120 characters.")
        String name,

        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 160, message = "Email is too long.")
        String email,

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters.")
        String password,

        @Size(max = 120, message = "Program is too long.")
        String program,

        @Min(value = 1, message = "Year must be between 1 and 8.")
        @Max(value = 8, message = "Year must be between 1 and 8.")
        Integer year,

        String caseId) {
}

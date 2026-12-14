package com.uniconnect.dto;

/** What the API says about a student. Never includes the password hash. */
public record StudentProfile(String studentId, String name, String email, String program, Integer year) {
}

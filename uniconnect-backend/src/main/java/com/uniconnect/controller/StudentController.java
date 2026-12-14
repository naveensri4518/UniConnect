package com.uniconnect.controller;

import com.uniconnect.dto.StudentProfile;
import com.uniconnect.security.AuthenticatedStudent;
import com.uniconnect.service.AuthService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final AuthService authService;

    public StudentController(AuthService authService) {
        this.authService = authService;
    }

    /** The signed-in student's profile. */
    @GetMapping("/me")
    public StudentProfile me(@AuthenticationPrincipal AuthenticatedStudent student) {
        return authService.profileOf(student.id());
    }
}

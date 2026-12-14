package com.uniconnect.controller;

import com.uniconnect.dto.AuthResponse;
import com.uniconnect.dto.LoginRequest;
import com.uniconnect.dto.RegisterRequest;
import com.uniconnect.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Creates an account. Send caseId plus X-Case-Token to link an anonymous case at the same time. */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            @RequestHeader(name = "X-Case-Token", required = false) String caseAccessToken) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, caseAccessToken));
    }

    /** Signs in with Student ID or email. Send caseId plus X-Case-Token to link an anonymous case. */
    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(name = "X-Case-Token", required = false) String caseAccessToken) {
        return authService.login(request, caseAccessToken);
    }
}

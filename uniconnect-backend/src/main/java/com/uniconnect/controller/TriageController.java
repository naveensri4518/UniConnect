package com.uniconnect.controller;

import com.uniconnect.dto.TriageAssessRequest;
import com.uniconnect.dto.TriageAssessResponse;
import com.uniconnect.service.TriageService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/triage")
public class TriageController {

    private final TriageService triageService;

    public TriageController(TriageService triageService) {
        this.triageService = triageService;
    }

    /** Runs the Screen 2 assessment. The X-Case-Token header from case creation is required. */
    @PostMapping("/assess")
    public TriageAssessResponse assess(
            @Valid @RequestBody TriageAssessRequest request,
            @RequestHeader(name = "X-Case-Token", required = false) String accessToken) {
        return triageService.assess(accessToken, request);
    }
}

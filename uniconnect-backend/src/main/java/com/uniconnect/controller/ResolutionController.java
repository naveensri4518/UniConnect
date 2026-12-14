package com.uniconnect.controller;

import com.uniconnect.dto.ResolutionRequest;
import com.uniconnect.dto.ResolutionResponse;
import com.uniconnect.dto.StudentCaseView;
import com.uniconnect.security.AuthenticatedStudent;
import com.uniconnect.service.ResolutionService;
import com.uniconnect.service.TrackerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The post-appointment check-in. Needs sign-in as the student who owns the case. */
@RestController
@RequestMapping("/api/cases/{caseId}")
public class ResolutionController {

    private final ResolutionService resolutionService;
    private final TrackerService trackerService;

    public ResolutionController(ResolutionService resolutionService, TrackerService trackerService) {
        this.resolutionService = resolutionService;
        this.trackerService = trackerService;
    }

    /** Submits "Resolved" or "Still stuck". One per case, and only once the check-in has opened. */
    @PostMapping("/resolution")
    public ResponseEntity<ResolutionResponse> submit(
            @PathVariable String caseId,
            @Valid @RequestBody ResolutionRequest request,
            @AuthenticationPrincipal AuthenticatedStudent student) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resolutionService.submit(student.id(), caseId, request));
    }

    /** Demo control: skips the 24-hour wait once every appointment is completed. Answers 404 when demo controls are off. */
    @PostMapping("/simulate-24h")
    public StudentCaseView simulate24h(
            @PathVariable String caseId,
            @AuthenticationPrincipal AuthenticatedStudent student) {
        resolutionService.simulate24hElapsed(student.id(), caseId);
        return trackerService.viewFor(student.id(), caseId);
    }
}

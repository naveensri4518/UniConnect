package com.uniconnect.controller;

import com.uniconnect.dto.CaseCreatedResponse;
import com.uniconnect.dto.CaseResponse;
import com.uniconnect.dto.CreateCaseRequest;
import com.uniconnect.dto.StudentCaseView;
import com.uniconnect.dto.UpdateCaseRequest;
import com.uniconnect.security.AuthenticatedStudent;
import com.uniconnect.service.CaseService;
import com.uniconnect.service.TrackerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cases")
public class CaseController {

    private final CaseService caseService;
    private final TrackerService trackerService;

    public CaseController(CaseService caseService, TrackerService trackerService) {
        this.caseService = caseService;
        this.trackerService = trackerService;
    }

    /** Anonymous intake. No login needed. */
    @PostMapping
    public ResponseEntity<CaseCreatedResponse> create(@Valid @RequestBody CreateCaseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(caseService.createAnonymousCase(request.needs()));
    }

    /** Reads a case. The X-Case-Token header from the create response is required. */
    @GetMapping("/{caseId}")
    public CaseResponse get(
            @PathVariable String caseId,
            @RequestHeader(name = "X-Case-Token", required = false) String accessToken) {
        return caseService.getCase(caseId, accessToken);
    }

    /** The signed-in student's cases with triage summaries and appointments. */
    @GetMapping("/student/me")
    public List<StudentCaseView> mine(@AuthenticationPrincipal AuthenticatedStudent student) {
        return trackerService.casesFor(student.id());
    }

    /** Links an anonymous case to the signed-in student. Needs the Bearer token and the case's X-Case-Token. */
    @PostMapping("/{caseId}/claim")
    public CaseResponse claim(
            @PathVariable String caseId,
            @RequestHeader(name = "X-Case-Token", required = false) String accessToken,
            @AuthenticationPrincipal AuthenticatedStudent student) {
        return caseService.claimCase(student.id(), caseId, accessToken);
    }

    /** Updates the note on a case. Only the owning student can do this. */
    @PatchMapping("/{caseId}")
    public CaseResponse update(
            @PathVariable String caseId,
            @Valid @RequestBody UpdateCaseRequest request,
            @AuthenticationPrincipal AuthenticatedStudent student) {
        return caseService.updateNote(student.id(), caseId, request.studentNote());
    }
}

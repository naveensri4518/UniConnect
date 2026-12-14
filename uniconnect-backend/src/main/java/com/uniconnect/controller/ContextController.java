package com.uniconnect.controller;

import com.uniconnect.dto.ContextPreviewResponse;
import com.uniconnect.dto.ContextView;
import com.uniconnect.dto.UpdateContextRequest;
import com.uniconnect.security.AuthenticatedStudent;
import com.uniconnect.service.ContextService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Context capsules. All of these need sign-in as the student who owns the case. */
@RestController
@RequestMapping("/api/cases/{caseId}/context")
public class ContextController {

    private final ContextService contextService;

    public ContextController(ContextService contextService) {
        this.contextService = contextService;
    }

    /** The case's three context bullets, plus the departments they can be shared with. */
    @GetMapping
    public ContextView get(@PathVariable String caseId, @AuthenticationPrincipal AuthenticatedStudent student) {
        return contextService.get(student.id(), caseId);
    }

    /** Edits bullet text, hides or shows a bullet, and chooses which department may see it. */
    @PutMapping
    public ContextView update(
            @PathVariable String caseId,
            @Valid @RequestBody UpdateContextRequest request,
            @AuthenticationPrincipal AuthenticatedStudent student) {
        return contextService.update(student.id(), caseId, request);
    }

    /** What one department would be shown. departmentId is the department code, for example "financial-aid". */
    @GetMapping("/preview")
    public ContextPreviewResponse preview(
            @PathVariable String caseId,
            @RequestParam("departmentId") String departmentId,
            @AuthenticationPrincipal AuthenticatedStudent student) {
        return contextService.preview(student.id(), caseId, departmentId);
    }
}

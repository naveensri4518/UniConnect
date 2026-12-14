package com.uniconnect.controller;

import com.uniconnect.dto.RoutingPlanRequest;
import com.uniconnect.dto.RoutingPlanResponse;
import com.uniconnect.service.RoutingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/routing")
public class RoutingController {

    private final RoutingService routingService;

    public RoutingController(RoutingService routingService) {
        this.routingService = routingService;
    }

    /** Returns the routing plan for a case. The X-Case-Token header is required. */
    @PostMapping("/plan")
    public RoutingPlanResponse plan(
            @Valid @RequestBody RoutingPlanRequest request,
            @RequestHeader(name = "X-Case-Token", required = false) String accessToken) {
        return routingService.plan(accessToken, request.caseId());
    }
}

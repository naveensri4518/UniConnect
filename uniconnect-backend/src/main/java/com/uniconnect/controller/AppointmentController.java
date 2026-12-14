package com.uniconnect.controller;

import com.uniconnect.dto.AvailableSlotsResponse;
import com.uniconnect.dto.ReservationSummary;
import com.uniconnect.dto.ReservationView;
import com.uniconnect.dto.ReserveRequest;
import com.uniconnect.security.AuthenticatedStudent;
import com.uniconnect.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    /** Open slots for one department. departmentId is the department code, for example "financial-aid". */
    @GetMapping("/available")
    public AvailableSlotsResponse available(@RequestParam("departmentId") String departmentId) {
        return appointmentService.available(departmentId);
    }

    /** Demo control: marks a confirmed appointment completed. Needs the Bearer token of the case owner. */
    @PostMapping("/{appointmentId}/complete")
    public ReservationView complete(
            @PathVariable String appointmentId,
            @AuthenticationPrincipal AuthenticatedStudent student) {
        return appointmentService.complete(student.id(), appointmentId);
    }

    /** Confirms a reserved appointment. Needs the Bearer token of the student who owns the case. */
    @PostMapping("/{appointmentId}/confirm")
    public ReservationView confirm(
            @PathVariable String appointmentId,
            @AuthenticationPrincipal AuthenticatedStudent student) {
        return appointmentService.confirm(student.id(), appointmentId);
    }

    /** Reserves up to two slots (primary and secondary). The X-Case-Token header is required. */
    @PostMapping("/reserve")
    public ResponseEntity<ReservationSummary> reserve(
            @Valid @RequestBody ReserveRequest request,
            @RequestHeader(name = "X-Case-Token", required = false) String accessToken) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.reserve(accessToken, request));
    }
}

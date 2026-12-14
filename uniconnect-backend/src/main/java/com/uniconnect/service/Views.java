package com.uniconnect.service;

import com.uniconnect.dto.DepartmentDetails;
import com.uniconnect.dto.ReservationView;
import com.uniconnect.dto.SlotView;
import com.uniconnect.entity.Appointment;
import com.uniconnect.entity.AppointmentSlot;
import com.uniconnect.entity.Department;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns entities into the public shapes the API returns. Call inside a transaction (lazy fields). */
final class Views {

    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    /** Appointment ids follow the case-id style: APT-1001, APT-1002, and so on. */
    private static final int APPOINTMENT_NUMBER_OFFSET = 1000;
    private static final Pattern APPOINTMENT_ID = Pattern.compile("^APT-(\\d{4,12})$");

    private Views() {
    }

    /** Turns "APT-1001" back into the row id 1. Anything else is a 400. */
    static Long parseAppointmentId(String appointmentId) {
        Matcher matcher = appointmentId == null ? null : APPOINTMENT_ID.matcher(appointmentId.trim());
        if (matcher == null || !matcher.matches()) {
            throw new IllegalArgumentException("appointmentId must look like APT-1001.");
        }
        long rowId = Long.parseLong(matcher.group(1)) - APPOINTMENT_NUMBER_OFFSET;
        if (rowId < 1) {
            throw new IllegalArgumentException("appointmentId must look like APT-1001.");
        }
        return rowId;
    }

    static DepartmentDetails department(Department d) {
        return new DepartmentDetails(d.getCode(), d.getName(), d.getCategory(), d.getLocation(), d.getContactEmail());
    }

    static String timeWindow(LocalDateTime start, LocalDateTime end) {
        return HOUR_MINUTE.format(start) + " - " + HOUR_MINUTE.format(end);
    }

    static SlotView slot(AppointmentSlot s) {
        return new SlotView(
                SlotIds.format(s.getId()),
                s.getStartsAt(),
                s.getStartsAt().toLocalDate().toString(),
                timeWindow(s.getStartsAt(), s.getEndsAt()));
    }

    static ReservationView reservation(Appointment a) {
        return new ReservationView(
                "APT-" + (APPOINTMENT_NUMBER_OFFSET + a.getId()),
                a.getNeedRole().name(),
                a.getStatus().name(),
                department(a.getDepartment()),
                SlotIds.format(a.getSlot().getId()),
                a.getAppointmentDate().toString(),
                a.getTimeWindow(),
                a.getCompletedAt());
    }
}

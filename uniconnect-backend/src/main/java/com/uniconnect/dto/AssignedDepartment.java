package com.uniconnect.dto;

/** A department assigned to a case, with whether it may see clinical context. */
public record AssignedDepartment(String code, String name, boolean isClinical) {
}

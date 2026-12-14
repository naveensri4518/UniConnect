package com.uniconnect.dto;

import java.util.List;

/** The student's context bullets plus the departments they can be shared with. bullets is empty until triage is done. */
public record ContextView(String caseId, List<ContextBulletView> bullets, List<AssignedDepartment> assignedDepartments) {
}

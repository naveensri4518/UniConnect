package com.uniconnect.dto;

/**
 * Raw, UNVALIDATED suggestion from Gemini or the built-in engine.
 * TriageService checks every field against allowed values before using it.
 */
public record AiTriageResult(
        String source,
        String primaryNeed,
        String secondaryNeed,
        String priorityBadge,
        boolean urgentEscalation,
        String explanation,
        String primaryDepartmentCode,
        String secondaryDepartmentCode) {

    public AiTriageResult withSource(String newSource) {
        return new AiTriageResult(newSource, primaryNeed, secondaryNeed, priorityBadge, urgentEscalation,
                explanation, primaryDepartmentCode, secondaryDepartmentCode);
    }
}

package com.uniconnect.dto;

/**
 * What happened when sign-in or registration tried to link an anonymous case.
 * A failed link never fails the sign-in. linked is false and message says why.
 */
public record CaseLinkResult(String caseId, boolean linked, String message) {
}

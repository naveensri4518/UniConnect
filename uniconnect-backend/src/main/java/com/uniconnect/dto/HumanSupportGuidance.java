package com.uniconnect.dto;

import java.util.List;

/** Shown when a case is escalated. Points to people, never claims UniConnect contacts anyone. */
public record HumanSupportGuidance(String headline, String message, List<String> steps) {
}

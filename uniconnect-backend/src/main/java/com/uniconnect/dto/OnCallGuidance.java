package com.uniconnect.dto;

import java.util.List;

/**
 * Shown for escalated cases. contact is the verified on-call number from configuration, or a clear
 * placeholder when none is set. UniConnect does not call anyone and does not place calls.
 */
public record OnCallGuidance(String headline, String message, String contact, List<String> steps) {
}

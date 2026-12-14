package com.uniconnect.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Public slot ids look like "SLOT0042". They wrap the numeric row id, so no extra column is needed. */
final class SlotIds {

    private static final Pattern FORMAT = Pattern.compile("^SLOT(\\d{1,9})$");

    private SlotIds() {
    }

    static String format(Long id) {
        return String.format("SLOT%04d", id);
    }

    /** Returns the numeric id, or throws IllegalArgumentException (a 400) for anything else. */
    static Long parse(String slotId) {
        Matcher matcher = slotId == null ? null : FORMAT.matcher(slotId.trim());
        if (matcher == null || !matcher.matches()) {
            throw new IllegalArgumentException("slotId must look like SLOT0001.");
        }
        return Long.parseLong(matcher.group(1));
    }
}

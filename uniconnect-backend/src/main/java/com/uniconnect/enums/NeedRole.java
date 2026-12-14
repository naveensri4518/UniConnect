package com.uniconnect.enums;

import java.util.Locale;

/** Which of the student's two needs an appointment is for. */
public enum NeedRole {
    PRIMARY,
    SECONDARY;

    /** Accepts "primary", "PRIMARY", " Secondary ", and so on. Anything else is a 400. */
    public static NeedRole parse(String value) {
        if (value == null) {
            throw new IllegalArgumentException("needRole is required (primary or secondary).");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("needRole must be primary or secondary.");
        }
    }
}

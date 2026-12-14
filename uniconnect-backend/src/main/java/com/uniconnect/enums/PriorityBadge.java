package com.uniconnect.enums;

/** How soon the student needs support. Declared from least to most urgent, so ordinal() orders them. */
public enum PriorityBadge {
    STANDARD_48H("Standard 48-hr"),
    PRIORITY_NEXT_DAY("Priority Next-Day"),
    URGENT_SAME_DAY("Urgent Same-Day");

    private final String label;

    PriorityBadge(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Returns the more urgent of two badges. A null argument is ignored. */
    public static PriorityBadge max(PriorityBadge a, PriorityBadge b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.ordinal() >= b.ordinal() ? a : b;
    }
}

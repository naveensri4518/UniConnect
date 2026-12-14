package com.uniconnect.enums;

import java.util.Arrays;

/** The 8 check-in cards on Screen 1. The code is the stable id the frontend sends. */
public enum IssueNeed {
    MONEY_FEE_STRESS("money-fee-stress", "Money/fee stress"),
    FALLING_BEHIND("falling-behind", "Falling behind in classes"),
    OVERWHELMED("overwhelmed", "Feeling overwhelmed"),
    EXAM_DEADLINE("exam-deadline", "Worried about an exam or deadline"),
    HOUSING("housing", "Problems with where I'm staying"),
    MESS_FOOD("mess-food", "Mess food quality or hygiene"),
    CLASS_ACCESS("class-access", "Need help accessing classes"),
    NOT_SURE("unsure", "Not sure where to start");

    private final String code;
    private final String label;

    IssueNeed(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public static IssueNeed fromCode(String code) {
        return Arrays.stream(values())
                .filter(need -> need.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown issue card id: " + code));
    }
}

package com.uniconnect.service;

import com.uniconnect.enums.IssueNeed;
import java.util.EnumMap;
import java.util.Map;

/** Default first-stop department for each check-in card. Codes match the seeded departments. */
final class NeedDepartments {

    private static final Map<IssueNeed, String> FIRST_STOP = new EnumMap<>(IssueNeed.class);

    static {
        FIRST_STOP.put(IssueNeed.MONEY_FEE_STRESS, "financial-aid");
        FIRST_STOP.put(IssueNeed.FALLING_BEHIND, "academic-advising");
        FIRST_STOP.put(IssueNeed.OVERWHELMED, "counseling-services");
        FIRST_STOP.put(IssueNeed.EXAM_DEADLINE, "academic-advising");
        FIRST_STOP.put(IssueNeed.HOUSING, "housing-accommodation");
        FIRST_STOP.put(IssueNeed.MESS_FOOD, "food-services");
        FIRST_STOP.put(IssueNeed.CLASS_ACCESS, "accessibility-services");
        // NOT_SURE has no default. It needs the student's description, or it becomes "Needs Review".
    }

    private NeedDepartments() {
    }

    /** Returns the department code for a card, or null when no single team fits. */
    static String codeFor(IssueNeed need) {
        return need == null ? null : FIRST_STOP.get(need);
    }
}

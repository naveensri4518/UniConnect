package com.uniconnect.service;

import com.uniconnect.dto.AiTriageInput;
import com.uniconnect.dto.AiTriageResult;
import com.uniconnect.enums.IssueNeed;
import com.uniconnect.enums.PriorityBadge;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Deterministic triage used when AI_PROVIDER=mock, when no Gemini key is set, and when Gemini fails.
 * Same input always gives the same output. It only routes. It never diagnoses.
 */
@Component
public class MockTriageEngine {

    /** Words in the student's description that point to one of the 8 cards. */
    private static final Map<IssueNeed, Pattern> NEED_KEYWORDS = new LinkedHashMap<>();

    /** Words that point to a department that has no card of its own. */
    private static final Map<String, Pattern> DEPARTMENT_KEYWORDS = new LinkedHashMap<>();

    private static final Pattern EXAM_IS_SOON = Pattern.compile("\\b(today|tonight|tomorrow)\\b", Pattern.CASE_INSENSITIVE);

    static {
        NEED_KEYWORDS.put(IssueNeed.MONEY_FEE_STRESS, words("fee", "fees", "tuition", "money", "loan", "scholarship", "afford", "payment", "pay"));
        NEED_KEYWORDS.put(IssueNeed.FALLING_BEHIND, words("behind", "missed", "attendance", "grades", "failing", "backlog", "assignments"));
        NEED_KEYWORDS.put(IssueNeed.OVERWHELMED, words("overwhelmed", "stressed", "burnout", "burnt", "exhausted", "too much", "lonely", "homesick"));
        NEED_KEYWORDS.put(IssueNeed.EXAM_DEADLINE, words("exam", "exams", "test", "deadline", "submission", "viva", "quiz"));
        NEED_KEYWORDS.put(IssueNeed.HOUSING, words("hostel", "room", "roommate", "accommodation", "housing", "rent", "warden"));
        NEED_KEYWORDS.put(IssueNeed.MESS_FOOD, words("mess", "food", "meal", "meals", "hygiene", "canteen", "dining"));
        NEED_KEYWORDS.put(IssueNeed.CLASS_ACCESS, words("wheelchair", "accessible", "ramp", "captions", "captioning", "disability", "portal", "login", "wifi", "wi-fi"));

        DEPARTMENT_KEYWORDS.put("career-development", words("internship", "placement", "resume", "résumé", "job", "career"));
        DEPARTMENT_KEYWORDS.put("international-support", words("visa", "international", "passport", "immigration"));
        DEPARTMENT_KEYWORDS.put("student-health", words("clinic", "doctor", "medicine", "sick", "fever", "injury"));
        DEPARTMENT_KEYWORDS.put("library-learning", words("library", "research", "thesis", "citation"));
    }

    private static Pattern words(String... terms) {
        StringBuilder regex = new StringBuilder("\\b(");
        for (int i = 0; i < terms.length; i++) {
            if (i > 0) {
                regex.append('|');
            }
            regex.append(Pattern.quote(terms[i]));
        }
        regex.append(")\\b");
        return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    public AiTriageResult classify(AiTriageInput input) {
        IssueNeed studentPrimary = IssueNeed.fromCode(input.primaryCardId());
        String description = input.description() == null ? "" : input.description();

        IssueNeed primary = studentPrimary;
        String primaryDepartment = NeedDepartments.codeFor(studentPrimary);

        // "Not sure where to start": try to work out the need from the student's own words.
        if (studentPrimary == IssueNeed.NOT_SURE && !description.isBlank()) {
            IssueNeed matched = bestNeedMatch(description);
            if (matched != null) {
                primary = matched;
                primaryDepartment = NeedDepartments.codeFor(matched);
            } else {
                primaryDepartment = firstDepartmentMatch(description);
            }
        }

        IssueNeed secondary = firstOtherSelectedNeed(input, primary);
        String secondaryDepartment = NeedDepartments.codeFor(secondary);

        PriorityBadge priority = input.studentUrgency();
        if (primary == IssueNeed.EXAM_DEADLINE && EXAM_IS_SOON.matcher(description).find()) {
            priority = PriorityBadge.max(priority, PriorityBadge.PRIORITY_NEXT_DAY);
        }

        return new AiTriageResult(
                "MOCK",
                primary.getCode(),
                secondary == null ? null : secondary.getCode(),
                priority.name(),
                false,
                null, // TriageService writes a deterministic explanation when this is null.
                primaryDepartment,
                secondaryDepartment);
    }

    private static IssueNeed bestNeedMatch(String description) {
        IssueNeed best = null;
        int bestScore = 0;
        for (Map.Entry<IssueNeed, Pattern> entry : NEED_KEYWORDS.entrySet()) {
            int score = 0;
            var matcher = entry.getValue().matcher(description);
            while (matcher.find()) {
                score++;
            }
            if (score > bestScore) { // Strictly greater, so ties keep the earlier card.
                best = entry.getKey();
                bestScore = score;
            }
        }
        return best;
    }

    private static String firstDepartmentMatch(String description) {
        for (Map.Entry<String, Pattern> entry : DEPARTMENT_KEYWORDS.entrySet()) {
            if (entry.getValue().matcher(description).find()) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** First selected card that is not the primary and not "Not sure". Null when none. */
    static IssueNeed firstOtherSelectedNeed(AiTriageInput input, IssueNeed primary) {
        for (String code : input.selectedNeedIds()) {
            IssueNeed need = IssueNeed.fromCode(code);
            if (need != primary && need != IssueNeed.NOT_SURE) {
                return need;
            }
        }
        return null;
    }
}

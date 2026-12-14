package com.uniconnect.service;

import com.uniconnect.dto.CaseCreatedResponse;
import com.uniconnect.dto.CaseResponse;
import com.uniconnect.entity.StudentCase;
import com.uniconnect.enums.IssueNeed;
import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.ResourceNotFoundException;
import com.uniconnect.repository.CaseRepository;
import com.uniconnect.repository.StudentRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaseService {

    /** Case numbers start at UC-1001 and follow the database id. */
    static final int CASE_NUMBER_OFFSET = 1000;
    static final String CASE_CODE_PREFIX = "UC-";
    static final int MAX_CARDS = 8;

    private final CaseRepository caseRepository;
    private final StudentRepository studentRepository;
    private final ContextService contextService;
    private final SecureRandom secureRandom = new SecureRandom();

    public CaseService(CaseRepository caseRepository, StudentRepository studentRepository,
                       ContextService contextService) {
        this.caseRepository = caseRepository;
        this.studentRepository = studentRepository;
        this.contextService = contextService;
    }

    /** Creates an anonymous case with the selected cards and returns a one-time access token. */
    @Transactional
    public CaseCreatedResponse createAnonymousCase(List<String> needCodes) {
        List<IssueNeed> needs = parseNeeds(needCodes);
        String accessToken = newAccessToken();

        StudentCase studentCase = new StudentCase();
        // Temporary unique value. Replaced below once the row has its numeric id.
        studentCase.setCaseCode("TMP-" + UUID.randomUUID());
        studentCase.setAnonymous(true);
        studentCase.setAccessTokenHash(sha256Hex(accessToken));
        studentCase.setPrimaryNeedId(needs.get(0).getCode());
        if (needs.size() > 1) {
            studentCase.setSecondaryNeedId(needs.get(1).getCode());
        }
        needs.forEach(need -> studentCase.getSelectedNeeds().add(need.getCode()));

        StudentCase saved = caseRepository.saveAndFlush(studentCase);
        saved.setCaseCode(CASE_CODE_PREFIX + (CASE_NUMBER_OFFSET + saved.getId()));
        caseRepository.save(saved);

        return new CaseCreatedResponse(saved.getCaseCode(), accessToken, toResponse(saved));
    }

    /** Returns the case only when the caller presents the matching access token. */
    @Transactional(readOnly = true)
    public CaseResponse getCase(String caseId, String accessToken) {
        return toResponse(requireCase(caseId, accessToken));
    }

    /**
     * Loads a case and checks the access token. Call inside a transaction if you need its lazy fields.
     * Shared by every endpoint that takes X-Case-Token, so they all fail the same way.
     */
    public StudentCase requireCase(String caseId, String accessToken) {
        return caseRepository.findByCaseCode(caseId)
                .filter(found -> tokenMatches(found.getAccessTokenHash(), accessToken))
                // Same message for "no such case" and "wrong token", so case ids cannot be probed.
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
    }

    /**
     * Same as requireCase, but also locks the case row until the transaction ends.
     * Use it for writes that must not run twice at once for the same case, such as reserving appointments.
     */
    public StudentCase requireCaseForUpdate(String caseId, String accessToken) {
        return caseRepository.findByCaseCodeForUpdate(caseId)
                .filter(found -> tokenMatches(found.getAccessTokenHash(), accessToken))
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
    }

    /**
     * Links an anonymous case to a signed-in student. The caller must present the case's access token, which
     * proves they started it. The case row is locked, so two students cannot claim it at the same moment.
     * Claiming a case you already own is allowed and changes nothing.
     */
    @Transactional
    public CaseResponse claimCase(Long studentId, String caseId, String accessToken) {
        StudentCase studentCase = requireCaseForUpdate(caseId, accessToken);

        if (studentCase.getStudent() != null) {
            if (studentCase.getStudent().getId().equals(studentId)) {
                return toResponse(studentCase);
            }
            throw new ConflictException("This case is already linked to another student account.");
        }

        studentCase.setStudent(studentRepository.getReferenceById(studentId));
        studentCase.setAnonymous(false);
        StudentCase saved = caseRepository.save(studentCase);
        contextService.ensureBullets(saved); // Linked cases get their context capsules right away.
        return toResponse(saved);
    }

    /** Lets the owning student change the note on their case. Anyone else gets "not found". */
    @Transactional
    public CaseResponse updateNote(Long studentId, String caseId, String note) {
        StudentCase studentCase = caseRepository.findByCaseCode(caseId)
                .filter(found -> found.getStudent() != null && found.getStudent().getId().equals(studentId))
                // Same answer for "no such case" and "someone else's case", so case ids cannot be probed.
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
        String trimmed = note == null ? "" : note.strip();
        studentCase.setStudentNote(trimmed.isEmpty() ? null : trimmed);
        return toResponse(caseRepository.save(studentCase));
    }

    /**
     * Loads a case the given student owns, and locks its row until the transaction ends.
     * A case that does not exist, is anonymous, or belongs to someone else all look the same: "not found".
     */
    public StudentCase requireOwnedCaseForUpdate(Long studentId, String caseId) {
        return caseRepository.findByCaseCodeForUpdate(caseId)
                .filter(found -> found.getStudent() != null && found.getStudent().getId().equals(studentId))
                .orElseThrow(() -> new ResourceNotFoundException("Case not found."));
    }

    private List<IssueNeed> parseNeeds(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one card.");
        }
        if (codes.size() > MAX_CARDS) {
            throw new IllegalArgumentException("You can choose up to " + MAX_CARDS + " cards.");
        }
        LinkedHashSet<IssueNeed> unique = new LinkedHashSet<>();
        for (String code : codes) {
            unique.add(IssueNeed.fromCode(code));
        }
        return new ArrayList<>(unique);
    }

    private static CaseResponse toResponse(StudentCase studentCase) {
        return new CaseResponse(
                studentCase.getCaseCode(),
                studentCase.isAnonymous(),
                List.copyOf(studentCase.getSelectedNeeds()),
                studentCase.getPrimaryNeedId(),
                studentCase.getSecondaryNeedId(),
                studentCase.getPriorityBadge().name(),
                studentCase.isUrgentEscalation(),
                studentCase.getResolutionStatus().name(),
                studentCase.getCreatedAt(),
                studentCase.getStudentNote());
    }

    private String newAccessToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean tokenMatches(String storedHash, String presentedToken) {
        if (presentedToken == null || presentedToken.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                storedHash.getBytes(StandardCharsets.UTF_8),
                sha256Hex(presentedToken).getBytes(StandardCharsets.UTF_8));
    }

    static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available on this JVM", ex);
        }
    }
}

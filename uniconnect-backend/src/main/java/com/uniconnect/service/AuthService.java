package com.uniconnect.service;

import com.uniconnect.dto.AuthResponse;
import com.uniconnect.dto.CaseLinkResult;
import com.uniconnect.dto.LoginRequest;
import com.uniconnect.dto.RegisterRequest;
import com.uniconnect.dto.StudentProfile;
import com.uniconnect.entity.Student;
import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.ResourceNotFoundException;
import com.uniconnect.repository.StudentRepository;
import com.uniconnect.security.JwtService;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Registration and sign-in. Both can link an anonymous case in the same call.
 * Linking happens after the account step succeeded and is its own transaction, so a failed link
 * (wrong token, already claimed) never undoes a registration or blocks a sign-in.
 */
@Service
public class AuthService {

    static final String BAD_CREDENTIALS_MESSAGE = "Invalid Student ID or password.";

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CaseService caseService;

    public AuthService(StudentRepository studentRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService, CaseService caseService) {
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.caseService = caseService;
    }

    public AuthResponse register(RegisterRequest request, String caseAccessToken) {
        String studentCode = request.studentId().trim().toUpperCase(Locale.ROOT);
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (studentRepository.existsByStudentCodeIgnoreCase(studentCode)) {
            throw new ConflictException("That Student ID is already registered.");
        }
        if (studentRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("That email is already registered.");
        }

        Student student = new Student();
        student.setStudentCode(studentCode);
        student.setFullName(request.name().trim());
        student.setEmail(email);
        student.setProgram(blankToNull(request.program()));
        student.setYearOfStudy(request.year());
        student.setPasswordHash(passwordEncoder.encode(request.password()));

        try {
            student = studentRepository.saveAndFlush(student);
        } catch (DataIntegrityViolationException ex) {
            // Two people registering the same ID at the same moment pass the checks above. The unique index decides.
            throw new ConflictException("That Student ID or email is already registered.");
        }

        return respond(student, request.caseId(), caseAccessToken);
    }

    public AuthResponse login(LoginRequest request, String caseAccessToken) {
        String identifier = request.identifier();
        if (identifier == null) {
            throw new IllegalArgumentException("Enter your Student ID or email.");
        }

        String studentCode;
        try {
            studentCode = authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(identifier, request.password()))
                    .getName();
        } catch (AuthenticationException ex) {
            // One message for "no such student" and "wrong password", so IDs cannot be probed.
            throw new BadCredentialsException(BAD_CREDENTIALS_MESSAGE);
        }

        Student student = studentRepository.findByStudentCodeIgnoreCase(studentCode)
                .orElseThrow(() -> new BadCredentialsException(BAD_CREDENTIALS_MESSAGE));
        return respond(student, request.caseId(), caseAccessToken);
    }

    public StudentProfile profileOf(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        return toProfile(student);
    }

    private AuthResponse respond(Student student, String caseId, String caseAccessToken) {
        CaseLinkResult link = linkCase(student, caseId, caseAccessToken);
        return new AuthResponse(jwtService.generate(student), "Bearer", jwtService.lifetimeSeconds(),
                toProfile(student), link);
    }

    private CaseLinkResult linkCase(Student student, String caseId, String caseAccessToken) {
        if (caseId == null || caseId.isBlank()) {
            return null;
        }
        try {
            caseService.claimCase(student.getId(), caseId.trim(), caseAccessToken);
            return new CaseLinkResult(caseId.trim(), true, "Your case " + caseId.trim() + " is now linked to your account.");
        } catch (ResourceNotFoundException ex) {
            return new CaseLinkResult(caseId.trim(), false,
                    "We couldn't link that case. Check that it was started in this browser.");
        } catch (ConflictException ex) {
            return new CaseLinkResult(caseId.trim(), false, ex.getMessage());
        }
    }

    static StudentProfile toProfile(Student student) {
        return new StudentProfile(student.getStudentCode(), student.getFullName(), student.getEmail(),
                student.getProgram(), student.getYearOfStudy());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

package com.uniconnect.security;

import com.uniconnect.repository.StudentRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Reads "Authorization: Bearer <token>" and, when the token is valid and the student still exists,
 * signs the request in. A missing or invalid token is simply ignored here. Whether that matters is decided
 * by the URL rules in SecurityConfig, so public endpoints keep working even if a stale token is sent.
 *
 * Not a Spring bean on purpose. A bean filter would also be registered with the servlet container,
 * where it runs before the security chain and its result is thrown away.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final StudentRepository studentRepository;

    public JwtAuthenticationFilter(JwtService jwtService, StudentRepository studentRepository) {
        this.jwtService = jwtService;
        this.studentRepository = studentRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER_PREFIX)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            jwtService.parse(header.substring(BEARER_PREFIX.length()).trim())
                    // A token for a deleted student must stop working.
                    .filter(student -> studentRepository.existsById(student.id()))
                    .ifPresent(student -> SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(
                                    student, null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")))));
        }
        chain.doFilter(request, response);
    }
}

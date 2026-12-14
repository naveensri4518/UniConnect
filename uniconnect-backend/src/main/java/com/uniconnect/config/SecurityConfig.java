package com.uniconnect.config;

import com.uniconnect.repository.StudentRepository;
import com.uniconnect.security.JwtAuthenticationFilter;
import com.uniconnect.security.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Who can call what.
 *
 * Public: health, sign-in and registration, and every step a student can take anonymously. Those anonymous
 * steps are protected by the per-case X-Case-Token header instead of a login.
 * Needs a signed-in student (Authorization: Bearer token): everything that belongs to an account.
 * Anything not listed also needs a signed-in student, so new endpoints are private unless made public here.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                                   StudentRepository studentRepository) throws Exception {
        http
            .cors(Customizer.withDefaults())
            // Stateless JSON API. The token travels in a header, not a cookie, so CSRF does not apply.
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, ex) ->
                        writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "Please sign in to continue."))
                .accessDeniedHandler((request, response, ex) ->
                        writeError(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden", "You do not have access to that.")))
            .authorizeHttpRequests(auth -> auth
                // Open to everyone.
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/health", "/actuator/health/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()

                // Account endpoints. Listed before the public case rules so the more specific paths win.
                .requestMatchers(HttpMethod.GET, "/api/cases/student/me").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/cases/{caseId}/claim").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/api/cases/{caseId}").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/appointments/{appointmentId}/confirm").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/appointments/{appointmentId}/complete").authenticated()
                .requestMatchers("/api/cases/{caseId}/context/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/cases/{caseId}/resolution", "/api/cases/{caseId}/simulate-24h").authenticated()
                .requestMatchers("/api/students/**").authenticated()

                // Anonymous steps. Each one checks X-Case-Token itself.
                .requestMatchers(HttpMethod.POST, "/api/cases").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/cases/{caseId}").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/triage/assess", "/api/routing/plan", "/api/appointments/reserve").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/appointments/available").permitAll()

                .anyRequest().authenticated())
            .addFilterBefore(new JwtAuthenticationFilter(jwtService, studentRepository),
                    UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Checks a password against StudentUserDetailsService. Used by AuthService for sign-in. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    private static void writeError(HttpServletResponse response, int status, String error, String message)
            throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"timestamp\":\"" + Instant.now() + "\",\"status\":" + status
                + ",\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
    }
}

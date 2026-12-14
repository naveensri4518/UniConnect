package com.uniconnect.security;

import com.uniconnect.config.JwtConfig;
import com.uniconnect.config.JwtConfig.JwtProperties;
import com.uniconnect.entity.Student;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Creates and checks the signed login tokens. The signing key comes from JWT_SECRET. */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private static final String ISSUER = "uniconnect";
    private static final String CLAIM_STUDENT_ID = "studentId";
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final Duration lifetime;

    public JwtService(JwtProperties props) {
        String secret = props.secret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must be set to a random string of at least " + MIN_SECRET_BYTES + " characters.");
        }
        if (JwtConfig.PUBLIC_PLACEHOLDER_SECRET.equals(secret)) {
            log.warn("JWT_SECRET is still the public placeholder from .env.example. Anyone who has read that file "
                    + "can forge login tokens. Set JWT_SECRET in .env to a random value before sharing or deploying this app.");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.lifetime = Duration.ofMinutes(props.expirationMinutes());
    }

    public String generate(Student student) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(student.getId()))
                .claim(CLAIM_STUDENT_ID, student.getStudentCode())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(lifetime)))
                .signWith(key)
                .compact();
    }

    public long lifetimeSeconds() {
        return lifetime.toSeconds();
    }

    /** Returns the student the token was issued to, or empty if it is forged, expired, or malformed. */
    public Optional<AuthenticatedStudent> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(new AuthenticatedStudent(
                    Long.valueOf(claims.getSubject()), claims.get(CLAIM_STUDENT_ID, String.class)));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}

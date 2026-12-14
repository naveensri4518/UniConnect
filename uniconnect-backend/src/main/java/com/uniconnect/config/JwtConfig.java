package com.uniconnect.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Configuration;

/** JWT settings. secret comes from JWT_SECRET. expirationMinutes from JWT_EXPIRATION_MINUTES. */
@Configuration
@EnableConfigurationProperties(JwtConfig.JwtProperties.class)
public class JwtConfig {

    /** The value shipped in .env.example. It is public, so a token signed with it can be forged by anyone. */
    public static final String PUBLIC_PLACEHOLDER_SECRET = "change-me-to-a-long-random-string-of-at-least-32-chars";

    @ConfigurationProperties(prefix = "app.jwt")
    public record JwtProperties(String secret, @DefaultValue("120") long expirationMinutes) {
    }
}

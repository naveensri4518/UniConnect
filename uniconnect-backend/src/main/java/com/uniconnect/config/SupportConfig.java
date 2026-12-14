package com.uniconnect.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Campus support contacts and background scheduling.
 * Contact values come from environment variables so real numbers never live in source code.
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(SupportConfig.SupportProperties.class)
public class SupportConfig {

    /**
     * Both values are blank until you set ONCALL_COUNSELOR_PHONE and TIER2_COORDINATOR_CONTACT to verified details.
     * The screens then show a clear placeholder instead of a made-up contact.
     */
    @ConfigurationProperties(prefix = "app.support")
    public record SupportProperties(
            @DefaultValue("") String onCallCounselorPhone,
            @DefaultValue("") String tier2CoordinatorContact) {
    }
}

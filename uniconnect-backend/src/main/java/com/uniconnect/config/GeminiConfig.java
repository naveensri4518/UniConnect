package com.uniconnect.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * AI provider settings. AI_PROVIDER selects "mock" (default) or "gemini".
 * Gemini is used only when AI_PROVIDER=gemini AND GEMINI_API_KEY is not blank.
 */
@Configuration
@EnableConfigurationProperties(GeminiConfig.AiProperties.class)
public class GeminiConfig {

    private static final Logger log = LoggerFactory.getLogger(GeminiConfig.class);

    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com";

    @ConfigurationProperties(prefix = "app.ai")
    public record AiProperties(@DefaultValue("mock") String provider, @DefaultValue Gemini gemini) {

        public record Gemini(@DefaultValue("") String apiKey, @DefaultValue("gemini-3.1-flash-lite") String model) {
        }

        public boolean geminiEnabled() {
            return "gemini".equalsIgnoreCase(provider)
                    && gemini.apiKey() != null
                    && !gemini.apiKey().isBlank();
        }
    }

    /** HTTP client for the Gemini REST API, with short timeouts so a slow API cannot stall a student. */
    @Bean
    public RestClient geminiRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(12_000);
        return RestClient.builder().baseUrl(GEMINI_BASE_URL).requestFactory(factory).build();
    }

    /** Logs the effective mode once at startup. The API key is never logged. */
    @Bean
    public ApplicationRunner aiModeLogger(AiProperties props) {
        return args -> {
            if (props.geminiEnabled()) {
                log.info("AI triage mode: GEMINI (model {}). The built-in engine is the fallback.", props.gemini().model());
            } else if ("gemini".equalsIgnoreCase(props.provider())) {
                log.warn("AI_PROVIDER=gemini but GEMINI_API_KEY is blank. Using the built-in MOCK engine.");
            } else {
                log.info("AI triage mode: MOCK (built-in deterministic engine).");
            }
        };
    }
}

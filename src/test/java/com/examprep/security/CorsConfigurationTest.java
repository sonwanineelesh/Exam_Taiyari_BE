package com.examprep.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.assertj.core.api.Assertions.assertThat;

class CorsConfigurationTest {
    @Test
    void allowsConfiguredFrontendOriginsAndPracticeApiPreflight() {
        MockEnvironment environment = new MockEnvironment()
            .withProperty("CORS_ALLOWED_ORIGINS", "http://localhost:5173,https://frontend.example");
        CorsConfigurationSource source = new NeonAuthConfiguration().corsConfigurationSource(environment);
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/tests/sample-quiz/attempts");
        request.addHeader("Origin", "https://frontend.example");

        CorsConfiguration configuration = source.getCorsConfiguration(request);

        assertThat(configuration).isNotNull();
        assertThat(configuration.checkOrigin("https://frontend.example")).isEqualTo("https://frontend.example");
        assertThat(configuration.getAllowedMethods()).contains("POST", "OPTIONS");
        assertThat(configuration.getAllowedHeaders()).contains("Authorization", "Content-Type");
    }
}

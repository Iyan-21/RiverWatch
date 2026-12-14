package com.riverwatch.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;

class CorsConfigurationTest {
    @Test
    void allowsOnlyTheConfiguredFrontendOrigin() {
        AppProperties properties = new AppProperties();
        properties.setCorsOrigin("  https://riverwatch.example  ");

        CorsConfiguration config = new SecurityConfig().corsConfigurationSource(properties)
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/profile"));

        assertNotNull(config);
        assertEquals(List.of("https://riverwatch.example"), config.getAllowedOrigins());
        assertEquals("https://riverwatch.example", config.checkOrigin("https://riverwatch.example"));
        assertNull(config.checkOrigin("https://attacker.example"));
        assertFalse(config.getAllowedOrigins().contains("*"));
    }

    @Test
    void doesNotRegisterWildcardCorsWhenFrontendOriginIsMissing() {
        AppProperties properties = new AppProperties();

        CorsConfiguration config = new SecurityConfig().corsConfigurationSource(properties)
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/profile"));

        assertNull(config);
    }
}

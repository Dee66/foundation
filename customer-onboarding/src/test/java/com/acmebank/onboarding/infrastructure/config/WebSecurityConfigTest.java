package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Unit tests for {@link WebSecurityConfig} structure and CORS configuration.
 *
 * <p>OWASP header and security chain integration tests are in {@code SecurityIntegrationTest}.
 * Deny-by-default authorization tests are in {@code SecurityIntegrationTest} and {@code
 * FilterChainEndToEndTest}.
 */
@DisplayName("WebSecurityConfig")
class WebSecurityConfigTest {

  private WebSecurityConfig config;

  @BeforeEach
  void setUp() {
    config = new WebSecurityConfig();
  }

  @Nested
  @DisplayName("annotations")
  class AnnotationTests {

    @Test
    @DisplayName("has @Configuration and @EnableWebSecurity")
    void class_hasRequiredAnnotations() {
      assertThat(WebSecurityConfig.class.isAnnotationPresent(Configuration.class))
          .as("@Configuration")
          .isTrue();
      assertThat(WebSecurityConfig.class.isAnnotationPresent(EnableWebSecurity.class))
          .as("@EnableWebSecurity")
          .isTrue();
    }
  }

  @Nested
  @DisplayName("CORS configuration")
  class CorsTests {

    private CorsConfiguration corsConfig;

    @BeforeEach
    void setUp() {
      var origins = List.of("http://localhost:3000", "http://localhost:4200");
      var source =
          (UrlBasedCorsConfigurationSource)
              config.corsConfigurationSource(new CorsProperties(origins));
      corsConfig = source.getCorsConfigurations().get("/**");
    }

    @Test
    @DisplayName("allows configured origins")
    void cors_allowedOrigins_matchProperties() {
      assertThat(corsConfig.getAllowedOrigins())
          .containsExactly("http://localhost:3000", "http://localhost:4200");
    }

    @Test
    @DisplayName("allows standard HTTP methods including PATCH")
    void cors_allowedMethods_includeAllStandard() {
      assertThat(corsConfig.getAllowedMethods())
          .containsExactlyInAnyOrder("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
    }

    @Test
    @DisplayName("allows required headers including Idempotency-Key and X-Correlation-ID")
    void cors_allowedHeaders_includeCustom() {
      assertThat(corsConfig.getAllowedHeaders())
          .contains("Authorization", "Content-Type", "X-Correlation-ID", "Idempotency-Key");
    }

    @Test
    @DisplayName("exposes X-Correlation-ID header")
    void cors_exposedHeaders_containsCorrelationId() {
      assertThat(corsConfig.getExposedHeaders()).containsExactly("X-Correlation-ID");
    }

    @Test
    @DisplayName("allows credentials")
    void cors_allowCredentials_isTrue() {
      assertThat(corsConfig.getAllowCredentials()).isTrue();
    }

    @Test
    @DisplayName("preflight max-age is 3600 seconds")
    void cors_maxAge_is3600() {
      assertThat(corsConfig.getMaxAge()).isEqualTo(3600L);
    }

    @Test
    @DisplayName("rejects origins not in allowlist")
    void cors_unlisted_origin_notAllowed() {
      var origin = corsConfig.checkOrigin("http://evil.com");
      assertThat(origin).isNull();
    }

    @Test
    @DisplayName("rejects wildcard origin (incompatible with credentials)")
    void cors_wildcardOrigin_throwsIllegalState() {
      var wildcardOrigins = List.of("*");
      assertThatThrownBy(() -> config.corsConfigurationSource(new CorsProperties(wildcardOrigins)))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("Wildcard");
    }
  }
}

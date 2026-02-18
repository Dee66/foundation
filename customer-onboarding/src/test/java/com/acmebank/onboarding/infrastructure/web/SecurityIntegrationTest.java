package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

/**
 * Integration tests that start the full server and verify security headers, CORS, and the Spring
 * Security filter chain are wired correctly.
 *
 * <p>These complement the unit tests in {@code WebSecurityConfigTest} by proving the entire filter
 * chain is active on real HTTP responses.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("Security Integration")
class SecurityIntegrationTest {

  @Autowired private TestRestTemplate restTemplate;

  @Nested
  @DisplayName("OWASP security headers")
  class SecurityHeaderTests {

    @Test
    @DisplayName("response contains X-Content-Type-Options: nosniff")
    void response_containsContentTypeOptions() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getHeaders().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
    }

    @Test
    @DisplayName("response contains X-Frame-Options: DENY")
    void response_containsFrameOptions() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getHeaders().getFirst("X-Frame-Options")).isEqualTo("DENY");
    }

    @Test
    @DisplayName("response contains Strict-Transport-Security")
    void response_containsHsts() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getHeaders().getFirst("Strict-Transport-Security"))
          .contains("max-age=31536000");
    }

    @Test
    @DisplayName("response contains Content-Security-Policy")
    void response_containsCsp() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getHeaders().getFirst("Content-Security-Policy"))
          .contains("default-src 'self'");
    }

    @Test
    @DisplayName("response contains Cache-Control: no-store")
    void response_containsCacheControl() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getHeaders().getFirst("Cache-Control")).contains("no-store");
    }

    @Test
    @DisplayName("response contains Permissions-Policy")
    void response_containsPermissionsPolicy() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getHeaders().getFirst("Permissions-Policy")).contains("camera=()");
    }

    @Test
    @DisplayName("response contains Referrer-Policy")
    void response_containsReferrerPolicy() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getHeaders().getFirst("Referrer-Policy"))
          .isEqualTo("strict-origin-when-cross-origin");
    }
  }

  @Nested
  @DisplayName("Spring Security filter chain")
  class SecurityFilterChainTests {

    @Test
    @DisplayName("actuator health endpoint accessible without authentication")
    void healthEndpoint_noAuth_returns200() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("unknown endpoint returns 401 (unauthenticated)")
    void unknownEndpoint_noAuth_deniedBySecurity() {
      var response = restTemplate.getForEntity("/api/v1/nonexistent", String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("POST request to unknown endpoint is denied (unauthenticated)")
    void postRequest_unknownEndpoint_isDenied() {
      var response = restTemplate.postForEntity("/api/v1/test", "{}", String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
  }

  @Nested
  @DisplayName("correlation ID")
  class CorrelationIdTests {

    @Test
    @DisplayName("response echoes back X-Correlation-ID from request")
    void correlationId_echoedInResponse() {
      var headers = new HttpHeaders();
      headers.set("X-Correlation-ID", "test-correlation-123");

      var response =
          restTemplate.exchange(
              "/actuator/health", HttpMethod.GET, new HttpEntity<>(headers), String.class);

      assertThat(response.getHeaders().getFirst("X-Correlation-ID"))
          .isEqualTo("test-correlation-123");
    }

    @Test
    @DisplayName("response generates correlation ID when none provided")
    void noCorrelationId_generatedInResponse() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getHeaders().getFirst("X-Correlation-ID")).isNotBlank();
    }
  }

  @Nested
  @DisplayName("CORS enforcement")
  class CorsTests {

    @Test
    @DisplayName("CORS preflight from disallowed origin is rejected")
    void corsPreflight_disallowedOrigin_rejected() {
      var headers = new HttpHeaders();
      headers.set("Origin", "https://evil.example.com");
      headers.set("Access-Control-Request-Method", "POST");

      var response =
          restTemplate.exchange(
              "/api/v1/test", HttpMethod.OPTIONS, new HttpEntity<>(headers), String.class);

      // No Access-Control-Allow-Origin header => CORS rejected
      assertThat(response.getHeaders().getFirst("Access-Control-Allow-Origin")).isNull();
    }

    @Test
    @DisplayName("simple cross-origin request from disallowed origin gets no CORS headers")
    void simpleRequest_disallowedOrigin_noCorsHeaders() {
      var headers = new HttpHeaders();
      headers.set("Origin", "https://attacker.com");

      var response =
          restTemplate.exchange(
              "/actuator/health", HttpMethod.GET, new HttpEntity<>(headers), String.class);

      assertThat(response.getHeaders().getFirst("Access-Control-Allow-Origin")).isNull();
    }
  }
}

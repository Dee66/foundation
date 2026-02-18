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
 * End-to-end plumbing test exercising the full HTTP pipeline. Complements {@link
 * SecurityIntegrationTest} by covering malicious input sanitisation, actuator surface validation,
 * and structured error format.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("Filter chain end-to-end")
class FilterChainEndToEndTest {

  @Autowired private TestRestTemplate restTemplate;

  @Nested
  @DisplayName("Correlation ID sanitisation")
  class CorrelationIdSanitisationTests {

    @Test
    @DisplayName("malicious correlation ID is rejected and replaced")
    void rejectsMaliciousCorrelationId() {
      var headers = new HttpHeaders();
      headers.set("X-Correlation-ID", "<script>alert(1)</script>");

      var response =
          restTemplate.exchange(
              "/actuator/health", HttpMethod.GET, new HttpEntity<>(headers), String.class);

      String correlationId = response.getHeaders().getFirst("X-Correlation-ID");
      assertThat(correlationId).doesNotContain("<script>").isNotBlank();
    }

    @Test
    @DisplayName("SQL injection in correlation ID is rejected")
    void rejectsSqlInjectionCorrelationId() {
      var headers = new HttpHeaders();
      headers.set("X-Correlation-ID", "'; DROP TABLE users; --");

      var response =
          restTemplate.exchange(
              "/actuator/health", HttpMethod.GET, new HttpEntity<>(headers), String.class);

      String correlationId = response.getHeaders().getFirst("X-Correlation-ID");
      assertThat(correlationId).doesNotContain("DROP");
    }
  }

  @Nested
  @DisplayName("Actuator surface")
  class ActuatorTests {

    @Test
    @DisplayName("health endpoint returns UP status")
    void healthEndpoint_returnsUp() {
      var response = restTemplate.getForEntity("/actuator/health", String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody()).contains("UP");
    }

    @Test
    @DisplayName("info endpoint is accessible")
    void infoEndpoint_isAccessible() {
      var response = restTemplate.getForEntity("/actuator/info", String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
  }

  @Nested
  @DisplayName("Error handling")
  class ErrorHandlingTests {

    @Test
    @DisplayName("unknown endpoint returns 401 (unauthenticated)")
    void unknownEndpoint_returns401() {
      var response = restTemplate.getForEntity("/api/v1/nonexistent", String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("denied responses include correlation ID header")
    void deniedResponse_includesCorrelationIdHeader() {
      var response = restTemplate.getForEntity("/api/v1/nonexistent", String.class);

      assertThat(response.getHeaders().getFirst("X-Correlation-ID")).isNotBlank();
    }

    @Test
    @DisplayName("denied response body matches ErrorResponse shape")
    void deniedResponse_matchesErrorResponseShape() {
      var response = restTemplate.getForEntity("/api/v1/nonexistent", String.class);
      String body = response.getBody();

      assertThat(body).isNotNull();
      assertThat(body).contains("\"timestamp\":");
      assertThat(body).contains("\"status\":401");
      assertThat(body).contains("\"error\":\"Unauthorized\"");
      assertThat(body).contains("\"message\":");
      assertThat(body).contains("\"path\":");
      assertThat(body).contains("\"correlationId\":");
      assertThat(body).contains("\"fieldErrors\":[]");
    }

    @Test
    @DisplayName("denied response correlationId matches header")
    void deniedResponse_correlationIdMatchesHeader() {
      var response = restTemplate.getForEntity("/api/v1/nonexistent", String.class);
      String headerCorrelationId = response.getHeaders().getFirst("X-Correlation-ID");
      String body = response.getBody();

      assertThat(body).isNotNull();
      assertThat(body).contains("\"correlationId\":\"" + headerCorrelationId + "\"");
    }
  }

  @Nested
  @DisplayName("POST plumbing")
  class PostPlumbingTests {

    @Test
    @DisplayName("POST to nonexistent endpoint returns 401 (unauthenticated)")
    void postToNonexistent_returns401() {
      var headers = new HttpHeaders();
      headers.set("Content-Type", "application/json");

      var response =
          restTemplate.exchange(
              "/api/v1/nonexistent",
              HttpMethod.POST,
              new HttpEntity<>("{}", headers),
              String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("POST with correlation ID propagates through filter chain")
    void postWithCorrelationId_propagatedInResponse() {
      var headers = new HttpHeaders();
      headers.set("Content-Type", "application/json");
      headers.set("X-Correlation-ID", "post-corr-123");

      var response =
          restTemplate.exchange(
              "/api/v1/test", HttpMethod.POST, new HttpEntity<>("{}", headers), String.class);

      assertThat(response.getHeaders().getFirst("X-Correlation-ID")).isEqualTo("post-corr-123");
    }

    @Test
    @DisplayName("POST denied response matches ErrorResponse shape")
    void postDenied_matchesErrorResponseShape() {
      var headers = new HttpHeaders();
      headers.set("Content-Type", "application/json");

      var response =
          restTemplate.exchange(
              "/api/v1/nonexistent",
              HttpMethod.POST,
              new HttpEntity<>("{}", headers),
              String.class);

      String body = response.getBody();
      assertThat(body).isNotNull();
      assertThat(body).contains("\"timestamp\":");
      assertThat(body).contains("\"status\":");
      assertThat(body).contains("\"error\":");
      assertThat(body).contains("\"path\":");
      assertThat(body).contains("\"correlationId\":");
    }
  }

  @Nested
  @DisplayName("Security headers on denied responses")
  class SecurityHeadersOnErrorTests {

    @Test
    @DisplayName("denied responses include OWASP security headers")
    void deniedResponse_includesSecurityHeaders() {
      var response = restTemplate.getForEntity("/api/v1/nonexistent", String.class);

      assertThat(response.getHeaders().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
      assertThat(response.getHeaders().getFirst("X-Frame-Options")).isEqualTo("DENY");
      assertThat(response.getHeaders().getFirst("Cache-Control")).contains("no-store");
    }
  }
}

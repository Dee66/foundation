package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.FilterChain;

@DisplayName("RequestMetricsFilter")
class RequestMetricsFilterTest {

  private MeterRegistry registry;
  private RequestMetricsFilter filter;

  @BeforeEach
  void setUp() {
    registry = new SimpleMeterRegistry();
    filter = new RequestMetricsFilter(registry);
  }

  @Nested
  @DisplayName("Metric recording")
  class MetricRecordingTests {

    @Test
    @DisplayName("records timer for POST request")
    void recordsTimer_postRequest() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/applications");
      MockHttpServletResponse response = new MockHttpServletResponse();
      response.setStatus(201);
      FilterChain chain = mock(FilterChain.class);

      filter.doFilterInternal(request, response, chain);

      Timer timer = registry.find("http.server.requests").timer();
      assertThat(timer).isNotNull();
      assertThat(timer).extracting(Timer::count).isEqualTo(1L);
      verify(chain).doFilter(request, response);
    }

    @Test
    @DisplayName("tags include method, uri, status, outcome")
    void recordsCorrectTags() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/status");
      MockHttpServletResponse response = new MockHttpServletResponse();
      response.setStatus(200);
      FilterChain chain = mock(FilterChain.class);

      filter.doFilterInternal(request, response, chain);

      Timer timer =
          registry
              .find("http.server.requests")
              .tag("method", "GET")
              .tag("status", "200")
              .tag("outcome", "SUCCESS")
              .timer();
      assertThat(timer).isNotNull();
    }

    @Test
    @DisplayName("normalizes lowercase UUID path segments to {id}")
    void normalizesLowercaseUuidSegments() throws Exception {
      MockHttpServletRequest request =
          new MockHttpServletRequest("GET", "/api/v1/users/550e8400-e29b-41d4-a716-446655440000");
      MockHttpServletResponse response = new MockHttpServletResponse();
      FilterChain chain = mock(FilterChain.class);

      filter.doFilterInternal(request, response, chain);

      Timer timer = registry.find("http.server.requests").tag("uri", "/api/v1/users/{id}").timer();
      assertThat(timer).isNotNull();
    }

    @Test
    @DisplayName("normalizes uppercase UUID path segments to {id} (RFC 4122)")
    void normalizesUppercaseUuidSegments() throws Exception {
      MockHttpServletRequest request =
          new MockHttpServletRequest("GET", "/api/v1/users/550E8400-E29B-41D4-A716-446655440000");
      MockHttpServletResponse response = new MockHttpServletResponse();
      FilterChain chain = mock(FilterChain.class);

      filter.doFilterInternal(request, response, chain);

      Timer timer = registry.find("http.server.requests").tag("uri", "/api/v1/users/{id}").timer();
      assertThat(timer).isNotNull();
    }

    @Test
    @DisplayName("records timing even when chain throws")
    void recordsOnException() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/fail");
      MockHttpServletResponse response = new MockHttpServletResponse();
      response.setStatus(500);
      FilterChain chain =
          (req, res) -> {
            throw new RuntimeException("boom");
          };

      try {
        filter.doFilterInternal(request, response, chain);
      } catch (RuntimeException ignored) {
      }

      Timer timer = registry.find("http.server.requests").timer();
      assertThat(timer).isNotNull();
      assertThat(timer).extracting(Timer::count).isEqualTo(1L);
    }
  }

  @Nested
  @DisplayName("Filtering")
  class FilteringTests {

    @Test
    @DisplayName("skips actuator endpoints")
    void skipsActuator() {
      MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
      assertThat(filter.shouldNotFilter(request)).isTrue();
    }

    @Test
    @DisplayName("does not skip application endpoints")
    void doesNotSkipApp() {
      MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/apps");
      assertThat(filter.shouldNotFilter(request)).isFalse();
    }
  }
}

package com.acmebank.onboarding.infrastructure.web;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Records HTTP request duration and count as Micrometer metrics ({@code http.server.requests}
 * timer), exposed via Prometheus. Skips actuator endpoints to avoid self-referential noise.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class RequestMetricsFilter extends OncePerRequestFilter {

  /** UUID pattern, case-insensitive per RFC 4122. */

  private static final Pattern UUID_PATTERN =
      Pattern.compile(
          "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

  /** Pure numeric path segments (e.g. /orders/42). */
  private static final Pattern NUMERIC_SEGMENT_PATTERN = Pattern.compile("/\\d+");

  private final MeterRegistry meterRegistry;

  public RequestMetricsFilter(MeterRegistry meterRegistry) {
    this.meterRegistry = meterRegistry;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {

    long start = System.nanoTime();
    try {
      filterChain.doFilter(request, response);
    } finally {
      long durationNanos = System.nanoTime() - start;
      String method = request.getMethod();
      String uri = normalizeUri(request.getRequestURI());
      // Tomcat defaults response status to 0 until the first write; treat 0 as 500 for metrics.
      int status = response.getStatus();
      if (status == 0) {
        status = 500;
      }
      String outcome = statusOutcome(status);

      Timer.builder("http.server.requests")
          .tag("method", method)
          .tag("uri", uri)
          .tag("status", String.valueOf(status))
          .tag("outcome", outcome)
          .register(meterRegistry)
          .record(durationNanos, TimeUnit.NANOSECONDS);
    }
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getRequestURI();
    return path.startsWith("/actuator/");
  }

  /** Replaces UUID and numeric path segments with {id} to prevent cardinality explosion. */
  private static String normalizeUri(String uri) {
    String normalized = UUID_PATTERN.matcher(uri).replaceAll("{id}");
    return NUMERIC_SEGMENT_PATTERN.matcher(normalized).replaceAll("/{id}");
  }

  private static String statusOutcome(int status) {
    return switch (status / 100) {
      case 1 -> "INFORMATIONAL";
      case 2 -> "SUCCESS";
      case 3 -> "REDIRECTION";
      case 4 -> "CLIENT_ERROR";
      default -> "SERVER_ERROR";
    };
  }
}

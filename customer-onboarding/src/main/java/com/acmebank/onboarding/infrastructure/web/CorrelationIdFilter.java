package com.acmebank.onboarding.infrastructure.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Propagates a correlation ID through the request lifecycle.
 *
 * <p>Reads X-Correlation-ID from the request header (or generates a UUID), stores it in SLF4J MDC
 * for log entries, and adds it to the response. Extends {@link OncePerRequestFilter} to prevent
 * double-execution on forwards and error dispatches.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

  public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
  public static final String CORRELATION_ID_MDC_KEY = "correlationId";

  private static final int MAX_CORRELATION_ID_LENGTH = 64;
  private static final Pattern CORRELATION_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9\\-_.]{1,64}$");

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws IOException, ServletException {

    String correlationId = resolveCorrelationId(request);

    try {
      MDC.put(CORRELATION_ID_MDC_KEY, correlationId);
      response.setHeader(CORRELATION_ID_HEADER, correlationId);
      chain.doFilter(request, response);
    } finally {
      MDC.remove(CORRELATION_ID_MDC_KEY);
    }
  }

  private String resolveCorrelationId(HttpServletRequest request) {
    String correlationId = request.getHeader(CORRELATION_ID_HEADER);
    if (correlationId == null || correlationId.isBlank() || !isValid(correlationId)) {
      correlationId = UUID.randomUUID().toString();
    }
    return correlationId;
  }

  private boolean isValid(String correlationId) {
    return correlationId.length() <= MAX_CORRELATION_ID_LENGTH
        && CORRELATION_ID_PATTERN.matcher(correlationId).matches();
  }
}

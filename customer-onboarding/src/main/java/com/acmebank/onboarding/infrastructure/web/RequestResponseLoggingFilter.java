package com.acmebank.onboarding.infrastructure.web;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import com.acmebank.onboarding.infrastructure.logging.PiiMaskingConverter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Filter that logs HTTP request and response details with PII sanitization.
 *
 * <p>Logs request method, URI, headers, and body at DEBUG level on entry.
 * Logs response status and body at DEBUG level on exit.
 * All log messages are sanitized through {@link PiiMaskingConverter}
 * to prevent accidental PII leakage to log files.</p>
 *
 * <p>Runs after the {@link CorrelationIdFilter} so that correlation IDs
 * are already available in MDC for log correlation.</p>
 *
 * @see PiiMaskingConverter
 * @see CorrelationIdFilter
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestResponseLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestResponseLoggingFilter.class);

    /** Maximum body length to log (to avoid flooding logs with large payloads). */
    static final int MAX_BODY_LOG_LENGTH = 2048;

    /** Content types worth logging body for. */
    private static final String JSON_CONTENT = "application/json";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain)
            throws ServletException, IOException {

        if (!log.isDebugEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        ContentCachingRequestWrapper wrappedRequest = wrapRequest(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        long startTime = System.nanoTime();

        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            long durationMs = (System.nanoTime() - startTime) / 1_000_000;

            logRequest(wrappedRequest);
            logResponse(wrappedResponse, durationMs);

            // Copy body back to the original response
            wrappedResponse.copyBodyToResponse();
        }
    }

    private ContentCachingRequestWrapper wrapRequest(HttpServletRequest request) {
        if (request instanceof ContentCachingRequestWrapper cached) {
            return cached;
        }
        return new ContentCachingRequestWrapper(request, MAX_BODY_LOG_LENGTH);
    }

    private void logRequest(ContentCachingRequestWrapper request) {
        String body = extractBody(request.getContentAsByteArray(), request.getContentType());
        String sanitizedBody = sanitize(body);

        log.debug("HTTP Request: method={}, uri={}, contentType={}, body={}",
                request.getMethod(),
                request.getRequestURI(),
                request.getContentType(),
                sanitizedBody);
    }

    private void logResponse(ContentCachingResponseWrapper response, long durationMs) {
        String body = extractBody(response.getContentAsByteArray(), response.getContentType());
        String sanitizedBody = sanitize(body);

        log.debug("HTTP Response: status={}, contentType={}, durationMs={}, body={}",
                response.getStatus(),
                response.getContentType(),
                durationMs,
                sanitizedBody);
    }

    /**
     * Extracts a body string, truncated to {@link #MAX_BODY_LOG_LENGTH}.
     * Only logs JSON content types; binary payloads are replaced with "[binary]".
     */
    String extractBody(byte[] content, String contentType) {
        if (content == null || content.length == 0) {
            return "[empty]";
        }
        if (contentType == null || !contentType.contains(JSON_CONTENT)) {
            return "[binary: " + content.length + " bytes]";
        }
        int length = Math.min(content.length, MAX_BODY_LOG_LENGTH);
        String body = new String(content, 0, length);
        if (content.length > MAX_BODY_LOG_LENGTH) {
            body += "...[truncated]";
        }
        return body;
    }

    /**
     * Sanitizes the body through PII masking.
     */
    String sanitize(String input) {
        if (input == null) {
            return "[null]";
        }
        return PiiMaskingConverter.maskPii(input);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // Skip logging for health checks and metrics (noisy endpoints)
        return path.startsWith("/actuator/health")
                || path.startsWith("/actuator/prometheus")
                || path.startsWith("/actuator/metrics");
    }
}

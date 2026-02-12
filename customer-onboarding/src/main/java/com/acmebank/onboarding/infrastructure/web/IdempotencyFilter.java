package com.acmebank.onboarding.infrastructure.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import com.acmebank.onboarding.application.port.out.IdempotencyStore;
import com.acmebank.onboarding.application.port.out.IdempotencyStore.IdempotencyRecord;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * HTTP filter that enforces request idempotency for mutating operations.
 *
 * <p>Clients include an {@code Idempotency-Key} header with a unique key.
 * If the same key has been seen before, the cached response is returned
 * without re-executing the operation. This prevents duplicate processing
 * from retries, network issues, or user double-clicks.</p>
 *
 * <p>Only applies to POST, PUT, and PATCH requests. GET and DELETE are
 * naturally idempotent and do not need key tracking.</p>
 *
 * @see IdempotencyStore
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class IdempotencyFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyFilter.class);

    /** Header name for the idempotency key. */
    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    /** Maximum length for idempotency keys. */
    static final int MAX_KEY_LENGTH = 128;

    private final IdempotencyStore idempotencyStore;

    /**
     * Constructs the filter.
     *
     * @param idempotencyStore the idempotency store implementation
     */
    public IdempotencyFilter(IdempotencyStore idempotencyStore) {
        if (idempotencyStore == null) {
            throw new IllegalArgumentException("IdempotencyStore must not be null");
        }
        this.idempotencyStore = idempotencyStore;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain)
            throws ServletException, IOException {

        String idempotencyKey = request.getHeader(IDEMPOTENCY_KEY_HEADER);

        // No key provided — proceed normally
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Validate key format
        if (idempotencyKey.length() > MAX_KEY_LENGTH) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"message\":\"Idempotency-Key header exceeds maximum length of " + MAX_KEY_LENGTH + "\"}");
            return;
        }

        // Check for existing record
        Optional<IdempotencyRecord> existing = idempotencyStore.find(idempotencyKey);
        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();

            if (record.responseStatus() != null && record.responseBody() != null) {
                // Return cached response
                log.debug("Idempotency hit: key={}, returning cached response (status={})",
                        idempotencyKey, record.responseStatus());
                response.setStatus(record.responseStatus());
                response.setContentType("application/json");
                response.getWriter().write(record.responseBody());
                return;
            }

            // Request is still being processed (concurrent duplicate)
            log.warn("Idempotency conflict: key={} is still being processed", idempotencyKey);
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"message\":\"A request with this idempotency key is already being processed\"}");
            return;
        }

        // Store new idempotency record
        ContentCachingRequestWrapper wrappedRequest = wrapRequest(request);
        String requestHash = hashRequestBody(wrappedRequest);

        IdempotencyRecord record = IdempotencyRecord.inProgress(
                idempotencyKey,
                request.getRequestURI(),
                request.getMethod(),
                requestHash);

        boolean stored = idempotencyStore.tryStore(record);
        if (!stored) {
            // Race condition: another thread stored the key between our check and store
            log.debug("Idempotency race: key={} was stored by another thread", idempotencyKey);
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"message\":\"A request with this idempotency key is already being processed\"}");
            return;
        }

        // Execute the request and cache the response
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
        try {
            filterChain.doFilter(wrappedRequest, wrappedResponse);

            // Cache the response
            String responseBody = new String(wrappedResponse.getContentAsByteArray(), StandardCharsets.UTF_8);
            idempotencyStore.updateResponse(idempotencyKey, wrappedResponse.getStatus(), responseBody);

            log.debug("Idempotency stored: key={}, status={}", idempotencyKey, wrappedResponse.getStatus());

        } catch (Exception ex) {
            // On failure, the record stays as "in-progress" with no response cached.
            // The TTL/cleanup will eventually remove it, allowing retry.
            log.warn("Idempotency: request failed for key={}, record will expire", idempotencyKey, ex);
            throw ex;
        } finally {
            wrappedResponse.copyBodyToResponse();
        }
    }

    private ContentCachingRequestWrapper wrapRequest(HttpServletRequest request) {
        if (request instanceof ContentCachingRequestWrapper cached) {
            return cached;
        }
        return new ContentCachingRequestWrapper(request);
    }

    /**
     * Computes SHA-256 hash of the request body for conflict detection.
     */
    String hashRequestBody(ContentCachingRequestWrapper request) {
        byte[] body = request.getContentAsByteArray();
        if (body.length == 0) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(body);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            // SHA-256 is guaranteed to be available on all JVMs
            throw new IllegalStateException("SHA-256 algorithm not available", ex);
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod();
        // Only apply to mutating methods — GET and DELETE are naturally idempotent
        return "GET".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method)
                || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method);
    }
}

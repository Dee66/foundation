package com.acmebank.onboarding.infrastructure.web;

import com.acmebank.onboarding.application.port.out.IdempotencyStore;
import com.acmebank.onboarding.application.port.out.IdempotencyStore.IdempotencyRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * Enforces request idempotency for mutating operations (POST, PUT, PATCH).
 *
 * <p>Clients include an {@code Idempotency-Key} header. If the same key has been seen before, the
 * cached response is returned without re-executing the operation.
 */
@Component
@ConditionalOnBean(IdempotencyStore.class)
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class IdempotencyFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(IdempotencyFilter.class);

  /** Header name for the idempotency key. */
  public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

  /** Maximum length for idempotency keys. */
  static final int MAX_KEY_LENGTH = 128;

  /** Allowed characters in idempotency keys: alphanumeric, hyphens, underscores, dots. */
  private static final Pattern KEY_PATTERN = Pattern.compile("^[a-zA-Z0-9\\-_.]{1,128}$");

  /** Methods exempt from idempotency enforcement (inherently idempotent or read-only). */
  private static final Set<String> IDEMPOTENT_OR_READONLY_METHODS =
      Set.of("GET", "DELETE", "HEAD", "OPTIONS");

  private final IdempotencyStore idempotencyStore;
  private final ObjectMapper objectMapper;

  /**
   * @param idempotencyStore the idempotency store implementation
   * @param objectMapper Jackson ObjectMapper for consistent JSON serialization
   */
  public IdempotencyFilter(IdempotencyStore idempotencyStore, ObjectMapper objectMapper) {
    this.idempotencyStore =
        Objects.requireNonNull(idempotencyStore, "IdempotencyStore must not be null");
    this.objectMapper = Objects.requireNonNull(objectMapper, "ObjectMapper must not be null");
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {

    String idempotencyKey = request.getHeader(IDEMPOTENCY_KEY_HEADER);

    // No key provided - proceed normally
    if (idempotencyKey == null || idempotencyKey.isBlank()) {
      filterChain.doFilter(request, response);
      return;
    }

    // Validate key format (alphanumeric, hyphens, underscores, dots; max 128 chars)
    if (!KEY_PATTERN.matcher(idempotencyKey).matches()) {
      writeJsonError(
          request,
          response,
          HttpServletResponse.SC_BAD_REQUEST,
          "Idempotency-Key must be 1-"
              + MAX_KEY_LENGTH
              + " alphanumeric, hyphen, underscore, or dot characters");
      return;
    }

    Optional<IdempotencyRecord> existing = idempotencyStore.find(idempotencyKey);
    if (existing.isPresent()) {
      IdempotencyRecord record = existing.get();

      if (record.responseStatus() != null && record.responseBody() != null) {
        // Verify the replay request has the same body as the original.
        // A different body with the same idempotency key is a client error (RFC 7231 best
        // practice).
        // Use wrapRequest() so an already-wrapped request's cached bytes are reused — creating a
        // second ContentCachingRequestWrapper would consume the stream a second time.
        ContentCachingRequestWrapper replayCheck = wrapRequest(request);
        // Force body read so getContentAsByteArray() is populated (no-op if already cached).
        replayCheck.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
        String incomingHash = hashRequestBody(replayCheck);
        if (!incomingHash.isEmpty() && !incomingHash.equals(record.requestHash())) {
          log.warn(
              "Idempotency conflict: key={} reused with a different request body", idempotencyKey);
          writeJsonError(
              request,
              response,
              422, // HTTP 422 Unprocessable Entity — same key, different body
              "Idempotency-Key was previously used with a different request body");
          return;
        }
        log.debug(
            "Idempotency hit: key={}, returning cached response (status={})",
            idempotencyKey,
            record.responseStatus());
        response.setStatus(record.responseStatus());
        response.setContentType("application/json");
        response.getWriter().write(record.responseBody());
        return;
      }

      // Request is still being processed (concurrent duplicate)
      log.warn("Idempotency conflict: key={} is still being processed", idempotencyKey);
      writeJsonError(
          request,
          response,
          HttpServletResponse.SC_CONFLICT,
          "A request with this idempotency key is already being processed");
      return;
    }

    // Store new idempotency record (hash is empty initially; computed after body is read)
    ContentCachingRequestWrapper wrappedRequest = wrapRequest(request);

    IdempotencyRecord record =
        IdempotencyRecord.inProgress(
            idempotencyKey, request.getRequestURI(), request.getMethod(), "");

    boolean stored = idempotencyStore.tryStore(record);
    if (!stored) {
      // Race condition: another thread stored the key between our check and store
      log.debug("Idempotency race: key={} was stored by another thread", idempotencyKey);
      writeJsonError(
          request,
          response,
          HttpServletResponse.SC_CONFLICT,
          "A request with this idempotency key is already being processed");
      return;
    }

    // Execute the request and cache the response
    ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
    try {
      filterChain.doFilter(wrappedRequest, wrappedResponse);

      // Compute request body hash after chain execution (body is now cached)
      String requestHash = hashRequestBody(wrappedRequest);
      if (!requestHash.isEmpty()) {
        log.debug("Idempotency request hash: key={}, hash={}", idempotencyKey, requestHash);
      }

      // Cache the response with the computed request hash
      String responseBody =
          new String(wrappedResponse.getContentAsByteArray(), StandardCharsets.UTF_8);
      idempotencyStore.updateResponse(
          idempotencyKey, wrappedResponse.getStatus(), responseBody, requestHash);

      log.debug(
          "Idempotency stored: key={}, status={}", idempotencyKey, wrappedResponse.getStatus());

    } catch (Exception ex) {
      // On failure, the record stays as "in-progress" with no response cached.
      // The TTL/cleanup will eventually remove it, allowing retry.
      log.warn("Idempotency: request failed for key={}, record will expire", idempotencyKey, ex);
      throw ex;
    } finally {
      // Always copy the buffered response bytes back to the original response — even if an
      // exception was thrown. Guarding with isCommitted() would suppress the flush when an
      // exception propagates, leaving the response body in the wrapper's buffer.
      wrappedResponse.copyBodyToResponse();
    }
  }

  private ContentCachingRequestWrapper wrapRequest(HttpServletRequest request) {
    if (request instanceof ContentCachingRequestWrapper cached) {
      return cached;
    }
    return new ContentCachingRequestWrapper(request);
  }

  /** Computes SHA-256 hash of the request body for conflict detection. */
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
    return IDEMPOTENT_OR_READONLY_METHODS.contains(
        request.getMethod().toUpperCase(java.util.Locale.ROOT));
  }

  /** Writes a JSON error response matching the {@link ErrorResponse} shape exactly. */
  private void writeJsonError(
      HttpServletRequest request, HttpServletResponse response, int status, String message)
      throws IOException {
    response.setStatus(status);
    response.setContentType("application/json");
    String correlationId = MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    ErrorResponse errorResponse =
        new ErrorResponse(
            Instant.now(),
            status,
            HttpStatus.valueOf(status).getReasonPhrase(),
            message,
            request.getRequestURI(),
            correlationId,
            List.of());
    objectMapper.writeValue(response.getWriter(), errorResponse);
  }
}

package com.acmebank.onboarding.infrastructure.web;

import java.time.Instant;
import java.util.List;

/**
 * Standard error response envelope used by both {@link
 * com.acmebank.onboarding.infrastructure.web.exception.ApiExceptionHandler ApiExceptionHandler} and
 * servlet filters. Ensures every error — regardless of where it originates — has the same JSON
 * shape.
 *
 * @param timestamp when the error occurred
 * @param status HTTP status code
 * @param error short error category (e.g. "Not Found", "Validation Failed")
 * @param message human-readable detail
 * @param path request path that triggered the error
 * @param correlationId correlation ID for tracing
 * @param fieldErrors field-level validation errors (empty list when not applicable)
 */
public record ErrorResponse(
    Instant timestamp,
    int status,
    String error,
    String message,
    String path,
    String correlationId,
    List<FieldError> fieldErrors) {

  /** Defensive compact constructor: guarantees fieldErrors is never null. */
  public ErrorResponse {
    fieldErrors = fieldErrors != null ? List.copyOf(fieldErrors) : List.of();
  }

  /** Field-level validation error detail. */
  public record FieldError(String field, String message) {}
}

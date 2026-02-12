package com.acmebank.onboarding.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

/**
 * Generic API response envelope for consistent response structure.
 *
 * <p>Wraps all successful API responses with metadata (timestamp, status) and the actual data
 * payload. Error responses use {@code ErrorResponse} from the exception handler instead.
 *
 * <p>Usage:
 *
 * <pre>{@code
 * // Single item response
 * return ResponseEntity.ok(ApiResponse.ok(entity));
 *
 * // Created response
 * return ResponseEntity.status(201).body(ApiResponse.created(entity));
 *
 * // No content
 * return ResponseEntity.ok(ApiResponse.noContent());
 * }</pre>
 *
 * @param <T> type of the response data
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(Instant timestamp, int status, T data, String message) {

  /** Compact constructor: validates status code range. */
  public ApiResponse {
    if (status < 100 || status > 599) {
      throw new IllegalArgumentException("HTTP status must be between 100 and 599, got: " + status);
    }
  }

  /**
   * @see #ok(Object, String)
   */
  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<>(Instant.now(), 200, data, null);
  }

  /**
   * @param data the response payload
   * @param message optional human-readable message
   */
  public static <T> ApiResponse<T> ok(T data, String message) {
    return new ApiResponse<>(Instant.now(), 200, data, message);
  }

  /** 201 Created. */
  public static <T> ApiResponse<T> created(T data) {
    return new ApiResponse<>(Instant.now(), 201, data, null);
  }

  /** 204 No Content. */
  public static ApiResponse<?> noContent() {
    return new ApiResponse<>(Instant.now(), 204, null, null);
  }

  /**
   * @see #of(int, Object, String)
   */
  public static <T> ApiResponse<T> of(int status, T data) {
    return new ApiResponse<>(Instant.now(), status, data, null);
  }

  /**
   * @param status HTTP status code
   * @param data the response payload
   * @param message optional human-readable message
   */
  public static <T> ApiResponse<T> of(int status, T data, String message) {
    return new ApiResponse<>(Instant.now(), status, data, message);
  }
}

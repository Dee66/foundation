package com.acmebank.onboarding.api;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Generic API response envelope for consistent response structure.
 *
 * <p>Wraps all successful API responses with metadata (timestamp, status)
 * and the actual data payload. Error responses use {@code ErrorResponse}
 * from the exception handler instead.</p>
 *
 * <p>Usage:</p>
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
public record ApiResponse<T>(
        Instant timestamp,
        int status,
        T data,
        String message
) {

    /**
     * Creates a 200 OK response with data.
     *
     * @param data the response payload
     * @param <T>  type of the data
     * @return API response with status 200
     */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(Instant.now(), 200, data, null);
    }

    /**
     * Creates a 200 OK response with data and a message.
     *
     * @param data    the response payload
     * @param message human-readable message
     * @param <T>     type of the data
     * @return API response with status 200
     */
    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(Instant.now(), 200, data, message);
    }

    /**
     * Creates a 201 Created response with data.
     *
     * @param data the created resource
     * @param <T>  type of the data
     * @return API response with status 201
     */
    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(Instant.now(), 201, data, null);
    }

    /**
     * Creates a 204 No Content response.
     *
     * @return API response with status 204 and no data
     */
    public static ApiResponse<?> noContent() {
        return new ApiResponse<>(Instant.now(), 204, null, null);
    }

    /**
     * Creates a response with custom status.
     *
     * @param status HTTP status code
     * @param data   the response payload
     * @param <T>    type of the data
     * @return API response with the specified status
     */
    public static <T> ApiResponse<T> of(int status, T data) {
        return new ApiResponse<>(Instant.now(), status, data, null);
    }

    /**
     * Creates a response with custom status and message.
     *
     * @param status  HTTP status code
     * @param data    the response payload
     * @param message human-readable message
     * @param <T>     type of the data
     * @return API response with the specified status and message
     */
    public static <T> ApiResponse<T> of(int status, T data, String message) {
        return new ApiResponse<>(Instant.now(), status, data, message);
    }
}

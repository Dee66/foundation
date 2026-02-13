package com.acmebank.onboarding.infrastructure.logging;

import java.time.Instant;
import java.util.Map;

/**
 * Structured audit event capturing who did what, when, and the outcome. Used by {@link AuditLogger}
 * and designed for indexing by log aggregation systems.
 *
 * @param timestamp when the event occurred
 * @param correlationId request correlation ID for tracing
 * @param userId the acting user (or "anonymous")
 * @param action what happened (e.g., "IDENTITY_VERIFICATION_REQUESTED")
 * @param outcome SUCCESS, FAILURE, or DENIED
 * @param resourceType the type of resource affected
 * @param resourceId the ID of the affected resource
 * @param metadata additional context
 */
public record AuditEvent(
    Instant timestamp,
    String correlationId,
    String userId,
    String action,
    Outcome outcome,
    String resourceType,
    String resourceId,
    Map<String, String> metadata) {

  public enum Outcome {
    SUCCESS,
    FAILURE,
    DENIED
  }

  /** Creates a success audit event with minimal metadata. */
  public static AuditEvent success(
      String correlationId, String userId, String action, String resourceType, String resourceId) {
    return new AuditEvent(
        Instant.now(),
        correlationId,
        userId,
        action,
        Outcome.SUCCESS,
        resourceType,
        resourceId,
        Map.of());
  }

  /** Creates a failure audit event. */
  public static AuditEvent failure(
      String correlationId,
      String userId,
      String action,
      String resourceType,
      String resourceId,
      String reason) {
    return new AuditEvent(
        Instant.now(),
        correlationId,
        userId,
        action,
        Outcome.FAILURE,
        resourceType,
        resourceId,
        Map.of("reason", reason));
  }

  /** Creates a denied audit event (authorization failure). */
  public static AuditEvent denied(
      String correlationId, String userId, String action, String resourceType) {
    return new AuditEvent(
        Instant.now(), correlationId, userId, action, Outcome.DENIED, resourceType, null, Map.of());
  }
}

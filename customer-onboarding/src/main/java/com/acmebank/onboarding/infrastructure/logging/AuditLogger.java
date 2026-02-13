package com.acmebank.onboarding.infrastructure.logging;

import com.acmebank.onboarding.infrastructure.security.SecurityContextHolder;
import net.logstash.logback.argument.StructuredArguments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * Writes structured audit entries to the {@code AUDIT} logger for compliance and traceability.
 *
 * <p>Usage:
 *
 * <pre>{@code
 * auditLogger.log("DOCUMENT_UPLOADED", "document", documentId);
 * auditLogger.log("IDENTITY_CHECK_FAILED", "application", appId, "DHA returned no match");
 * }</pre>
 */
@Component
public class AuditLogger {

  private static final Logger audit = LoggerFactory.getLogger("AUDIT");

  /** Logs a successful audit event as structured JSON. */
  public void log(String action, String resourceType, String resourceId) {
    String userId = SecurityContextHolder.get().userId();
    String correlationId = MDC.get("correlationId");

    AuditEvent event = AuditEvent.success(correlationId, userId, action, resourceType, resourceId);
    audit.info("Audit event", StructuredArguments.fields(event));
  }

  /** Logs a failed audit event with a reason as structured JSON. */
  public void log(String action, String resourceType, String resourceId, String reason) {
    String userId = SecurityContextHolder.get().userId();
    String correlationId = MDC.get("correlationId");

    AuditEvent event =
        AuditEvent.failure(correlationId, userId, action, resourceType, resourceId, reason);
    audit.warn("Audit event", StructuredArguments.fields(event));
  }

  /** Logs an authorization denial as structured JSON. */
  public void denied(String action, String resourceType) {
    String userId = SecurityContextHolder.get().userId();
    String correlationId = MDC.get("correlationId");

    AuditEvent event = AuditEvent.denied(correlationId, userId, action, resourceType);
    audit.warn("Audit event", StructuredArguments.fields(event));
  }
}

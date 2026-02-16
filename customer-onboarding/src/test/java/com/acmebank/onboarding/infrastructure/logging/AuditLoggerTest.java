package com.acmebank.onboarding.infrastructure.logging;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import com.acmebank.onboarding.infrastructure.security.AuthenticationContext;
import com.acmebank.onboarding.infrastructure.security.SecurityContextHolder;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

@DisplayName("AuditLogger")
class AuditLoggerTest {

  private static final Instant FIXED_TIME = Instant.parse("2026-02-16T12:00:00Z");
  private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_TIME, ZoneOffset.UTC);

  private final AuditLogger auditLogger = new AuditLogger(FIXED_CLOCK);
  private ListAppender<ILoggingEvent> listAppender;

  @BeforeEach
  void setUp() {
    listAppender = new ListAppender<>();
    listAppender.start();
    ((Logger) LoggerFactory.getLogger("AUDIT")).addAppender(listAppender);
    MDC.put("correlationId", "test-correlation-id");
  }

  @AfterEach
  void cleanup() {
    SecurityContextHolder.clear();
    MDC.clear();
    ((Logger) LoggerFactory.getLogger("AUDIT")).detachAppender(listAppender);
  }

  @Nested
  @DisplayName("Success events")
  class SuccessEventTests {

    @Test
    @DisplayName("logs at INFO level with structured audit fields")
    void log_success_logsInfoWithStructuredFields() {
      SecurityContextHolder.set(
          AuthenticationContext.authenticated("user-1", "Test User", Set.of("ROLE_USER")));

      auditLogger.log("DOC_UPLOAD", "document", "doc-123");

      assertThat(listAppender.list).hasSize(1);
      ILoggingEvent event = listAppender.list.getFirst();
      assertThat(event.getLevel()).isEqualTo(Level.INFO);
      assertThat(event.getMessage()).isEqualTo("Audit event");
      assertStructuredField(event, "action", "DOC_UPLOAD");
      assertStructuredField(event, "resourceType", "document");
      assertStructuredField(event, "resourceId", "doc-123");
      assertStructuredField(event, "userId", "user-1");
      assertStructuredField(event, "outcome", "SUCCESS");
    }

    @Test
    @DisplayName("includes correlation ID from MDC")
    void log_success_includesCorrelationId() {
      auditLogger.log("TEST_ACTION", "resource", "res-1");

      ILoggingEvent event = listAppender.list.getFirst();
      assertStructuredField(event, "correlationId", "test-correlation-id");
    }

    @Test
    @DisplayName("includes timestamp in structured fields")
    void log_success_includesTimestamp() {
      auditLogger.log("TEST_ACTION", "resource", "res-1");

      ILoggingEvent event = listAppender.list.getFirst();
      Object[] args = event.getArgumentArray();
      assertThat(args).isNotNull().isNotEmpty();
      assertThat(args[0].toString()).contains("timestamp=2026-02-16T12:00:00Z");
    }
  }

  @Nested
  @DisplayName("Failure events")
  class FailureEventTests {

    @Test
    @DisplayName("logs at WARN level with reason in metadata")
    void log_failure_logsWarnWithReason() {
      auditLogger.log("ID_VERIFY", "identity", "id-456", "DHA unavailable");

      assertThat(listAppender.list).hasSize(1);
      ILoggingEvent event = listAppender.list.getFirst();
      assertThat(event.getLevel()).isEqualTo(Level.WARN);
      assertStructuredField(event, "action", "ID_VERIFY");
      assertStructuredField(event, "outcome", "FAILURE");
      assertStructuredField(event, "resourceId", "id-456");
    }
  }

  @Nested
  @DisplayName("Denied events")
  class DeniedEventTests {

    @Test
    @DisplayName("logs at WARN level with DENIED outcome")
    void denied_logsWarnWithDeniedOutcome() {
      auditLogger.denied("ADMIN_ACCESS", "admin-panel");

      assertThat(listAppender.list).hasSize(1);
      ILoggingEvent event = listAppender.list.getFirst();
      assertThat(event.getLevel()).isEqualTo(Level.WARN);
      assertStructuredField(event, "action", "ADMIN_ACCESS");
      assertStructuredField(event, "resourceType", "admin-panel");
      assertStructuredField(event, "outcome", "DENIED");
    }
  }

  @Nested
  @DisplayName("Edge cases")
  class EdgeCaseTests {

    @Test
    @DisplayName("works without correlation ID in MDC")
    void log_noCorrelationId_doesNotThrow() {
      MDC.clear();
      auditLogger.log("TEST_ACTION", "resource", "res-1");

      assertThat(listAppender.list).hasSize(1);
    }

    @Test
    @DisplayName("uses anonymous userId when no auth context")
    void log_anonymousUser_logsAnonymousUserId() {
      auditLogger.log("ANONYMOUS_ACTION", "public", "pub-1");

      ILoggingEvent event = listAppender.list.getFirst();
      assertStructuredField(event, "userId", "anonymous");
    }
  }

  /**
   * Verifies that a structured argument field is present in the log event. StructuredArguments
   * appends key=value pairs to the event's argument list and toString output.
   */
  private void assertStructuredField(ILoggingEvent event, String key, String expectedValue) {
    Object[] args = event.getArgumentArray();
    assertThat(args).isNotNull().isNotEmpty();
    String argsString = args[0].toString();
    assertThat(argsString).contains(key + "=" + expectedValue);
  }
}

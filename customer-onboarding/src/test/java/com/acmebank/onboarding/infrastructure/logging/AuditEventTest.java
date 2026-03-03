package com.acmebank.onboarding.infrastructure.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("AuditEvent")
class AuditEventTest {

  @Nested
  @DisplayName("Factory methods")
  class FactoryTests {

    @Test
    @DisplayName("success creates event with SUCCESS outcome")
    void success_setsOutcome() {
      AuditEvent event = AuditEvent.success("corr-1", "user-1", "LOGIN", "session", "sess-id");

      assertThat(event.outcome()).isEqualTo(AuditEvent.Outcome.SUCCESS);
      assertThat(event.correlationId()).isEqualTo("corr-1");
      assertThat(event.userId()).isEqualTo("user-1");
      assertThat(event.action()).isEqualTo("LOGIN");
      assertThat(event.resourceType()).isEqualTo("session");
      assertThat(event.resourceId()).isEqualTo("sess-id");
      assertThat(event.metadata()).isEmpty();
      assertThat(event.timestamp()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    @DisplayName("failure includes reason in metadata")
    void failure_includesReason() {
      AuditEvent event =
          AuditEvent.failure("corr-2", "user-2", "VERIFY_ID", "identity", "id-123", "DHA timeout");

      assertThat(event.outcome()).isEqualTo(AuditEvent.Outcome.FAILURE);
      assertThat(event.metadata()).containsEntry("reason", "DHA timeout");
    }

    @Test
    @DisplayName("denied creates event with DENIED outcome and null resourceId")
    void denied_setsOutcome() {
      AuditEvent event = AuditEvent.denied("corr-3", "user-3", "ACCESS_ADMIN", "admin-panel");

      assertThat(event.outcome()).isEqualTo(AuditEvent.Outcome.DENIED);
      assertThat(event.resourceId()).isNull();
    }
  }

  @Nested
  @DisplayName("Clock injection")
  class ClockInjectionTests {

    private static final Instant FIXED_TIME = Instant.parse("2026-02-16T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_TIME, ZoneOffset.UTC);

    @Test
    @DisplayName("success with fixed clock captures exact timestamp")
    void success_withFixedClock_capturesExactTimestamp() {
      AuditEvent event =
          AuditEvent.success("corr-1", "user-1", "LOGIN", "session", "sess-id", FIXED_CLOCK);

      assertThat(event.timestamp()).isEqualTo(FIXED_TIME);
      assertThat(event.outcome()).isEqualTo(AuditEvent.Outcome.SUCCESS);
    }

    @Test
    @DisplayName("failure with fixed clock captures exact timestamp")
    void failure_withFixedClock_capturesExactTimestamp() {
      AuditEvent event =
          AuditEvent.failure(
              "corr-2", "user-2", "VERIFY_ID", "identity", "id-123", "timeout", FIXED_CLOCK);

      assertThat(event.timestamp()).isEqualTo(FIXED_TIME);
      assertThat(event.outcome()).isEqualTo(AuditEvent.Outcome.FAILURE);
    }

    @Test
    @DisplayName("denied with fixed clock captures exact timestamp")
    void denied_withFixedClock_capturesExactTimestamp() {
      AuditEvent event =
          AuditEvent.denied("corr-3", "user-3", "ACCESS_ADMIN", "admin-panel", FIXED_CLOCK);

      assertThat(event.timestamp()).isEqualTo(FIXED_TIME);
      assertThat(event.outcome()).isEqualTo(AuditEvent.Outcome.DENIED);
    }
  }
}

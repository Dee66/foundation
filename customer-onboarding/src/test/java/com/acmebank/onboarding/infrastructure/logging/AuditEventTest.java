package com.acmebank.onboarding.infrastructure.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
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

}

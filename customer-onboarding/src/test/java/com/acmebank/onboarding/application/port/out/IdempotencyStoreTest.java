package com.acmebank.onboarding.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("IdempotencyStore")
class IdempotencyStoreTest {

  @Nested
  @DisplayName("IdempotencyRecord")
  class IdempotencyRecordTest {

    @Nested
    @DisplayName("inProgress factory method")
    class InProgressTests {

      @Test
      @DisplayName("creates record with null response fields")
      void inProgress_validArgs_responseFieldsAreNull() {
        Instant before = Instant.now();
        var record =
            IdempotencyStore.IdempotencyRecord.inProgress(
                "key-001", "/api/v1/applications", "POST", "sha256-abc");

        assertThat(record.responseStatus()).isNull();
        assertThat(record.responseBody()).isNull();
      }

      @Test
      @DisplayName("preserves key, endpoint, method, and requestHash")
      void inProgress_validArgs_preservesInputFields() {
        var record =
            IdempotencyStore.IdempotencyRecord.inProgress(
                "key-002", "/api/v1/documents", "PUT", "sha256-def");

        assertThat(record.key()).isEqualTo("key-002");
        assertThat(record.endpoint()).isEqualTo("/api/v1/documents");
        assertThat(record.method()).isEqualTo("PUT");
        assertThat(record.requestHash()).isEqualTo("sha256-def");
      }

      @Test
      @DisplayName("sets createdAt to approximately now")
      void inProgress_validArgs_setsCreatedAtToNow() {
        Instant before = Instant.now();
        var record =
            IdempotencyStore.IdempotencyRecord.inProgress(
                "key-003", "/api/v1/test", "POST", "hash-123");
        Instant after = Instant.now();

        assertThat(record.createdAt()).isAfterOrEqualTo(before);
        assertThat(record.createdAt()).isBeforeOrEqualTo(after);
      }
    }

  }
}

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

    @Nested
    @DisplayName("Direct construction")
    class DirectConstructionTests {

      @Test
      @DisplayName("construction_allFields_preservesValues")
      void construction_allFields_preservesValues() {
        Instant now = Instant.now();
        var record =
            new IdempotencyStore.IdempotencyRecord(
                "key-100", "/api/v1/done", "POST", "hash-xyz", 200, "{\"id\":\"1\"}", now);

        assertThat(record.key()).isEqualTo("key-100");
        assertThat(record.endpoint()).isEqualTo("/api/v1/done");
        assertThat(record.method()).isEqualTo("POST");
        assertThat(record.requestHash()).isEqualTo("hash-xyz");
        assertThat(record.responseStatus()).isEqualTo(200);
        assertThat(record.responseBody()).isEqualTo("{\"id\":\"1\"}");
        assertThat(record.createdAt()).isEqualTo(now);
      }
    }

    @Nested
    @DisplayName("Record semantics")
    class RecordSemanticsTests {

      @Test
      @DisplayName("equality_sameFields_areEqual")
      void equality_sameFields_areEqual() {
        Instant now = Instant.now();
        var a =
            new IdempotencyStore.IdempotencyRecord(
                "key-1", "/api", "GET", "hash", 200, "body", now);
        var b =
            new IdempotencyStore.IdempotencyRecord(
                "key-1", "/api", "GET", "hash", 200, "body", now);

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
      }

      @Test
      @DisplayName("equality_differentKey_areNotEqual")
      void equality_differentKey_areNotEqual() {
        Instant now = Instant.now();
        var a =
            new IdempotencyStore.IdempotencyRecord(
                "key-1", "/api", "GET", "hash", 200, "body", now);
        var b =
            new IdempotencyStore.IdempotencyRecord(
                "key-2", "/api", "GET", "hash", 200, "body", now);

        assertThat(a).isNotEqualTo(b);
      }
    }
  }
}

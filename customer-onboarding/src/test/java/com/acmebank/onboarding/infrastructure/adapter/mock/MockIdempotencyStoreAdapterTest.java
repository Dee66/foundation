package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.acmebank.onboarding.application.port.out.IdempotencyStore.IdempotencyRecord;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("MockIdempotencyStoreAdapter")
class MockIdempotencyStoreAdapterTest {

    private MockIdempotencyStoreAdapter store;

    @BeforeEach
    void setUp() {
        store = new MockIdempotencyStoreAdapter();
    }

    @Nested
    @DisplayName("tryStore()")
    class TryStoreTests {

        @Test
        @DisplayName("returns true for first request with key")
        void tryStore_newKey_returnsTrue() {
            var record = IdempotencyRecord.inProgress("key-1", "/api/test", "POST", "hash123");

            assertThat(store.tryStore(record)).isTrue();
            assertThat(store.size()).isEqualTo(1);
        }

        @Test
        @DisplayName("returns false for duplicate key")
        void tryStore_duplicateKey_returnsFalse() {
            var record1 = IdempotencyRecord.inProgress("key-1", "/api/test", "POST", "hash123");
            var record2 = IdempotencyRecord.inProgress("key-1", "/api/test", "POST", "hash456");

            store.tryStore(record1);
            assertThat(store.tryStore(record2)).isFalse();
            assertThat(store.size()).isEqualTo(1);
        }

        @Test
        @DisplayName("allows different keys")
        void tryStore_differentKeys_bothStored() {
            var record1 = IdempotencyRecord.inProgress("key-1", "/api/test", "POST", "hash1");
            var record2 = IdempotencyRecord.inProgress("key-2", "/api/test", "POST", "hash2");

            assertThat(store.tryStore(record1)).isTrue();
            assertThat(store.tryStore(record2)).isTrue();
            assertThat(store.size()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("find()")
    class FindTests {

        @Test
        @DisplayName("finds existing record")
        void find_existingKey_returnsRecord() {
            var record = IdempotencyRecord.inProgress("key-1", "/api/test", "POST", "hash");
            store.tryStore(record);

            var found = store.find("key-1");

            assertThat(found).isPresent();
            assertThat(found.get().endpoint()).isEqualTo("/api/test");
        }

        @Test
        @DisplayName("returns empty for nonexistent key")
        void find_nonexistentKey_returnsEmpty() {
            assertThat(store.find("nonexistent")).isEmpty();
        }
    }

    @Nested
    @DisplayName("updateResponse()")
    class UpdateResponseTests {

        @Test
        @DisplayName("updates response for existing record")
        void updateResponse_existingKey_updatesFields() {
            var record = IdempotencyRecord.inProgress("key-1", "/api/test", "POST", "hash");
            store.tryStore(record);

            store.updateResponse("key-1", 201, "{\"id\":\"uuid\"}");

            var updated = store.find("key-1");
            assertThat(updated).isPresent();
            assertThat(updated.get().responseStatus()).isEqualTo(201);
            assertThat(updated.get().responseBody()).isEqualTo("{\"id\":\"uuid\"}");
        }
    }

    @Nested
    @DisplayName("deleteExpired()")
    class DeleteExpiredTests {

        @Test
        @DisplayName("deletes records older than threshold")
        void deleteExpired_oldRecords_deleted() {
            var record = IdempotencyRecord.inProgress("key-1", "/api/test", "POST", "hash");
            store.tryStore(record);

            // Delete anything older than 1 hour in the future (should delete everything)
            int deleted = store.deleteExpired(Instant.now().plus(1, ChronoUnit.HOURS));

            assertThat(deleted).isEqualTo(1);
            assertThat(store.size()).isZero();
        }

        @Test
        @DisplayName("keeps records newer than threshold")
        void deleteExpired_newRecords_kept() {
            var record = IdempotencyRecord.inProgress("key-1", "/api/test", "POST", "hash");
            store.tryStore(record);

            // Delete anything older than 1 hour ago (should keep everything)
            int deleted = store.deleteExpired(Instant.now().minus(1, ChronoUnit.HOURS));

            assertThat(deleted).isZero();
            assertThat(store.size()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("clear()")
    class ClearTests {

        @Test
        @DisplayName("removes all records")
        void clear_afterStoring_emptyStore() {
            store.tryStore(IdempotencyRecord.inProgress("key-1", "/a", "POST", "h1"));
            store.tryStore(IdempotencyRecord.inProgress("key-2", "/b", "POST", "h2"));

            store.clear();

            assertThat(store.size()).isZero();
        }
    }

    @Nested
    @DisplayName("IdempotencyRecord")
    class IdempotencyRecordTests {

        @Test
        @DisplayName("inProgress creates record with null response")
        void inProgress_createsWithNullResponse() {
            var record = IdempotencyRecord.inProgress("key", "/api/test", "POST", "hash");

            assertThat(record.key()).isEqualTo("key");
            assertThat(record.endpoint()).isEqualTo("/api/test");
            assertThat(record.method()).isEqualTo("POST");
            assertThat(record.requestHash()).isEqualTo("hash");
            assertThat(record.responseStatus()).isNull();
            assertThat(record.responseBody()).isNull();
            assertThat(record.createdAt()).isNotNull();
        }
    }
}

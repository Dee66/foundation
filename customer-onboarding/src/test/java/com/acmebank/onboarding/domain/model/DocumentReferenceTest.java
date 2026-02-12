package com.acmebank.onboarding.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("DocumentReference")
class DocumentReferenceTest {

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("creates valid reference with all fields")
        void constructor_validArgs_createsReference() {
            var ref = new DocumentReference("key-123", "my-bucket", "af-south-1");

            assertThat(ref.storageKey()).isEqualTo("key-123");
            assertThat(ref.bucket()).isEqualTo("my-bucket");
            assertThat(ref.region()).isEqualTo("af-south-1");
        }

        @Test
        @DisplayName("rejects null storageKey")
        void constructor_nullStorageKey_throws() {
            assertThatThrownBy(() -> new DocumentReference(null, "bucket", "region"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("storageKey");
        }

        @Test
        @DisplayName("rejects null bucket")
        void constructor_nullBucket_throws() {
            assertThatThrownBy(() -> new DocumentReference("key", null, "region"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("bucket");
        }

        @Test
        @DisplayName("rejects null region")
        void constructor_nullRegion_throws() {
            assertThatThrownBy(() -> new DocumentReference("key", "bucket", null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("region");
        }

        @Test
        @DisplayName("rejects blank storageKey")
        void constructor_blankStorageKey_throws() {
            assertThatThrownBy(() -> new DocumentReference("  ", "bucket", "region"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("storageKey");
        }
    }

    @Nested
    @DisplayName("generate()")
    class GenerateTests {

        @Test
        @DisplayName("creates reference with UUID storage key")
        void generate_validArgs_uuidStorageKey() {
            var ref = DocumentReference.generate("my-bucket", "af-south-1");

            assertThat(ref.storageKey()).isNotBlank();
            // Verify it's a valid UUID
            UUID.fromString(ref.storageKey());
            assertThat(ref.bucket()).isEqualTo("my-bucket");
            assertThat(ref.region()).isEqualTo("af-south-1");
        }

        @Test
        @DisplayName("generates unique keys on each call")
        void generate_multipleCalls_uniqueKeys() {
            var ref1 = DocumentReference.generate("bucket", "region");
            var ref2 = DocumentReference.generate("bucket", "region");

            assertThat(ref1.storageKey()).isNotEqualTo(ref2.storageKey());
        }
    }

    @Nested
    @DisplayName("value object semantics")
    class ValueObjectTests {

        @Test
        @DisplayName("equal references are equal")
        void equals_sameValues_equal() {
            var ref1 = new DocumentReference("key", "bucket", "region");
            var ref2 = new DocumentReference("key", "bucket", "region");

            assertThat(ref1).isEqualTo(ref2);
            assertThat(ref1.hashCode()).isEqualTo(ref2.hashCode());
        }

        @Test
        @DisplayName("different references are not equal")
        void equals_differentValues_notEqual() {
            var ref1 = new DocumentReference("key1", "bucket", "region");
            var ref2 = new DocumentReference("key2", "bucket", "region");

            assertThat(ref1).isNotEqualTo(ref2);
        }
    }
}

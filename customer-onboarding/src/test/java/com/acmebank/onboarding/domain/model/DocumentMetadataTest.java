package com.acmebank.onboarding.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("DocumentMetadata")
class DocumentMetadataTest {

    private static final Instant NOW = Instant.now();

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("creates valid metadata with all fields")
        void constructor_validArgs_createsMetadata() {
            var meta = new DocumentMetadata("doc.pdf", "application/pdf", 1024L, "abc123", NOW);

            assertThat(meta.filename()).isEqualTo("doc.pdf");
            assertThat(meta.contentType()).isEqualTo("application/pdf");
            assertThat(meta.sizeBytes()).isEqualTo(1024L);
            assertThat(meta.checksum()).isEqualTo("abc123");
            assertThat(meta.uploadedAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("rejects null filename")
        void constructor_nullFilename_throws() {
            assertThatThrownBy(() -> new DocumentMetadata(null, "application/pdf", 1024L, "abc", NOW))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("filename");
        }

        @Test
        @DisplayName("rejects blank filename")
        void constructor_blankFilename_throws() {
            assertThatThrownBy(() -> new DocumentMetadata("  ", "application/pdf", 1024L, "abc", NOW))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("filename");
        }

        @Test
        @DisplayName("rejects null contentType")
        void constructor_nullContentType_throws() {
            assertThatThrownBy(() -> new DocumentMetadata("doc.pdf", null, 1024L, "abc", NOW))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("contentType");
        }

        @Test
        @DisplayName("rejects blank contentType")
        void constructor_blankContentType_throws() {
            assertThatThrownBy(() -> new DocumentMetadata("doc.pdf", " ", 1024L, "abc", NOW))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("contentType");
        }

        @Test
        @DisplayName("rejects null checksum")
        void constructor_nullChecksum_throws() {
            assertThatThrownBy(() -> new DocumentMetadata("doc.pdf", "application/pdf", 1024L, null, NOW))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("checksum");
        }

        @Test
        @DisplayName("rejects null uploadedAt")
        void constructor_nullUploadedAt_throws() {
            assertThatThrownBy(() -> new DocumentMetadata("doc.pdf", "application/pdf", 1024L, "abc", null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("uploadedAt");
        }

        @Test
        @DisplayName("rejects zero size")
        void constructor_zeroSize_throws() {
            assertThatThrownBy(() -> new DocumentMetadata("doc.pdf", "application/pdf", 0L, "abc", NOW))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("sizeBytes");
        }

        @Test
        @DisplayName("rejects negative size")
        void constructor_negativeSize_throws() {
            assertThatThrownBy(() -> new DocumentMetadata("doc.pdf", "application/pdf", -1L, "abc", NOW))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("sizeBytes");
        }
    }

    @Nested
    @DisplayName("constants")
    class ConstantsTests {

        @Test
        @DisplayName("MAX_SIZE_BYTES is 10 MB")
        void maxSizeBytes_is10MB() {
            assertThat(DocumentMetadata.MAX_SIZE_BYTES).isEqualTo(10L * 1024 * 1024);
        }
    }
}

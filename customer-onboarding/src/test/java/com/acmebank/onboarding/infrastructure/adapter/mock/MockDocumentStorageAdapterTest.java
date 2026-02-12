package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

/**
 * Tests for {@link MockDocumentStorageAdapter}.
 */
@DisplayName("MockDocumentStorageAdapter")
class MockDocumentStorageAdapterTest {

    private MockDocumentStorageAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new MockDocumentStorageAdapter();
    }

    @Test
    @DisplayName("upload returns a storage key")
    void upload_returnsKey() {
        String key = adapter.upload(new byte[]{1, 2, 3}, "image/png", Map.of("type", "id-doc"));

        assertThat(key).startsWith("mock-");
        assertThat(adapter.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("upload handles null data")
    void upload_handlesNullData() {
        String key = adapter.upload(null, "application/pdf", Map.of());

        assertThat(key).isNotBlank();
    }

    @Test
    @DisplayName("download returns uploaded data")
    void download_returnsUploadedData() {
        byte[] data = {10, 20, 30};
        String key = adapter.upload(data, "image/jpeg", Map.of());

        byte[] downloaded = adapter.download(key);

        assertThat(downloaded).isEqualTo(data);
    }

    @Test
    @DisplayName("download returns empty for unknown key")
    void download_returnsEmptyForUnknownKey() {
        byte[] downloaded = adapter.download("nonexistent-key");

        assertThat(downloaded).isEmpty();
    }

    @Test
    @DisplayName("delete removes stored document")
    void delete_removesDocument() {
        String key = adapter.upload(new byte[]{1}, "text/plain", Map.of());
        assertThat(adapter.size()).isEqualTo(1);

        adapter.delete(key);

        assertThat(adapter.size()).isZero();
    }

    @Test
    @DisplayName("generatePresignedUrl returns URL with key and expiry")
    void generatePresignedUrl_returnsUrl() {
        String url = adapter.generatePresignedUrl("test-key", Duration.ofMinutes(15));

        assertThat(url)
                .contains("test-key")
                .contains("expires=900");
    }
}

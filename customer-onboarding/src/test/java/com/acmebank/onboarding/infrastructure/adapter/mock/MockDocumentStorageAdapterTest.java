package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.acmebank.onboarding.domain.exception.EntityNotFoundException;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
    String key = adapter.upload(new byte[] {1, 2, 3}, "image/png", Map.of("type", "id-doc"));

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
  @DisplayName("download throws EntityNotFoundException for unknown key")
  void download_unknownKey_throwsEntityNotFoundException() {
    assertThatThrownBy(() -> adapter.download("nonexistent-key"))
        .isInstanceOf(EntityNotFoundException.class)
        .hasMessageContaining("nonexistent-key");
  }

  @Test
  @DisplayName("delete removes stored document")
  void delete_removesDocument() {
    String key = adapter.upload(new byte[] {1}, "text/plain", Map.of());
    assertThat(adapter.size()).isEqualTo(1);

    adapter.delete(key);

    assertThat(adapter.size()).isZero();
  }

  @Test
  @DisplayName("delete throws EntityNotFoundException for unknown key")
  void delete_unknownKey_throwsEntityNotFoundException() {
    assertThatThrownBy(() -> adapter.delete("nonexistent-key"))
        .isInstanceOf(EntityNotFoundException.class)
        .hasMessageContaining("nonexistent-key");
  }

  @Test
  @DisplayName("generatePresignedUrl returns URL with key and expiry")
  void generatePresignedUrl_returnsUrl() {
    // Upload first so the key exists — presigned URL for a real key.
    String key = adapter.upload(new byte[] {1, 2}, "image/png", Map.of());

    String url = adapter.generatePresignedUrl(key, Duration.ofMinutes(15));

    assertThat(url).contains(key).contains("expires=900");
  }

  @Test
  @DisplayName("generatePresignedUrl returns URL even for missing key (with warning)")
  void generatePresignedUrl_missingKey_returnsUrlWithWarning() {
    // Real S3 presigned URLs work even for non-existent keys; mock mirrors that but logs a warning.
    String url = adapter.generatePresignedUrl("ghost-key", Duration.ofHours(1));

    assertThat(url).contains("ghost-key").contains("expires=3600");
  }
}

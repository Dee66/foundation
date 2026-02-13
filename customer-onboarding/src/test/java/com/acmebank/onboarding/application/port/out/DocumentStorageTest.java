package com.acmebank.onboarding.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Contract tests for the {@link DocumentStorage} port interface.
 *
 * <p>Validates the interface shape and that a minimal implementation satisfies the contract.
 */
@DisplayName("DocumentStorage")
class DocumentStorageTest {

  @Nested
  @DisplayName("Upload")
  class UploadTests {

    @Test
    @DisplayName("returns a non-null storage key")
    void upload_validInput_returnsStorageKey() {
      DocumentStorage storage = testStorage();

      String key = storage.upload("hello".getBytes(), "text/plain", Map.of());

      assertThat(key).isNotNull().isNotBlank();
    }

    @Test
    @DisplayName("accepts metadata map")
    void upload_withMetadata_returnsKey() {
      DocumentStorage storage = testStorage();

      String key =
          storage.upload(
              "doc".getBytes(),
              "application/pdf",
              Map.of("category", "identity", "owner", "user-1"));

      assertThat(key).isNotBlank();
    }

    @Test
    @DisplayName("accepts empty byte array")
    void upload_emptyData_returnsKey() {
      DocumentStorage storage = testStorage();

      String key = storage.upload(new byte[0], "text/plain", Map.of());

      assertThat(key).isNotBlank();
    }

    @Test
    @DisplayName("accepts empty metadata")
    void upload_emptyMetadata_returnsKey() {
      DocumentStorage storage = testStorage();

      String key = storage.upload("data".getBytes(), "text/plain", Map.of());

      assertThat(key).isNotBlank();
    }
  }

  @Nested
  @DisplayName("Download")
  class DownloadTests {

    @Test
    @DisplayName("returns byte array for stored document")
    void download_existingKey_returnsBytes() {
      DocumentStorage storage = testStorage();
      String key = storage.upload("content".getBytes(), "text/plain", Map.of());

      byte[] downloaded = storage.download(key);

      assertThat(downloaded).isEqualTo("content".getBytes());
    }

    @Test
    @DisplayName("returns null for unknown key (contract allows null or exception)")
    void download_unknownKey_returnsNull() {
      DocumentStorage storage = testStorage();

      byte[] result = storage.download("nonexistent-key");

      assertThat(result).isNull();
    }
  }

  @Nested
  @DisplayName("Delete")
  class DeleteTests {

    @Test
    @DisplayName("does not throw for existing key")
    void delete_existingKey_doesNotThrow() {
      DocumentStorage storage = testStorage();
      String key = storage.upload("temp".getBytes(), "text/plain", Map.of());

      assertThatCode(() -> storage.delete(key)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("does not throw for unknown key")
    void delete_unknownKey_doesNotThrow() {
      DocumentStorage storage = testStorage();

      assertThatCode(() -> storage.delete("nonexistent-key")).doesNotThrowAnyException();
    }
  }

  @Nested
  @DisplayName("Presigned URL")
  class PresignedUrlTests {

    @Test
    @DisplayName("returns a non-null URL string")
    void generatePresignedUrl_validKey_returnsUrl() {
      DocumentStorage storage = testStorage();
      String key = storage.upload("file".getBytes(), "image/png", Map.of());

      String url = storage.generatePresignedUrl(key, Duration.ofMinutes(15));

      assertThat(url).isNotNull().isNotBlank();
    }
  }

  /** Minimal in-memory implementation to verify the contract compiles and runs. */
  private static DocumentStorage testStorage() {
    var store = new java.util.concurrent.ConcurrentHashMap<String, byte[]>();
    return new DocumentStorage() {
      @Override
      public String upload(byte[] data, String contentType, Map<String, String> metadata) {
        String key = java.util.UUID.randomUUID().toString();
        store.put(key, data);
        return key;
      }

      @Override
      public byte[] download(String storageKey) {
        return store.get(storageKey);
      }

      @Override
      public void delete(String storageKey) {
        store.remove(storageKey);
      }

      @Override
      public String generatePresignedUrl(String storageKey, Duration expiry) {
        return "https://storage.example.com/" + storageKey + "?expires=" + expiry.toSeconds();
      }
    };
  }
}

package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.DocumentStorage;
import com.acmebank.onboarding.domain.exception.EntityNotFoundException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Mock implementation of {@link DocumentStorage} for local development.
 *
 * <p>Stores documents in-memory using a {@link ConcurrentHashMap} instead of S3. Activated only
 * under the {@code dev} profile. Data is lost on restart; this is intentional for a dev mock.
 */
@Component
@Profile("dev")
public class MockDocumentStorageAdapter implements DocumentStorage {

  private static final Logger log = LoggerFactory.getLogger(MockDocumentStorageAdapter.class);

  private final Map<String, byte[]> store = new ConcurrentHashMap<>();

  @Override
  public String upload(
      final byte[] data, final String contentType, final Map<String, String> metadata) {
    String key = "mock-" + UUID.randomUUID();
    store.put(key, data != null ? data : new byte[0]);
    log.info(
        "MOCK: upload - key={}, contentType={}, size={} bytes, metadata={}",
        key,
        contentType,
        data != null ? data.length : 0,
        metadata);
    return key;
  }

  @Override
  public byte[] download(final String storageKey) {
    log.info("MOCK: download - key={}", storageKey);
    byte[] data = store.get(storageKey);
    if (data == null) {
      throw new EntityNotFoundException("Document", storageKey);
    }
    return data;
  }

  @Override
  public void delete(final String storageKey) {
    log.info("MOCK: delete - key={}", storageKey);
    store.remove(storageKey);
  }

  @Override
  public String generatePresignedUrl(final String storageKey, final Duration expiry) {
    log.info("MOCK: generatePresignedUrl - key={}, expiry={}", storageKey, expiry);
    return "https://mock-s3.local/" + storageKey + "?expires=" + expiry.toSeconds();
  }

  /** Returns the current number of stored documents (visible for testing). */
  int size() {
    return store.size();
  }

  /** Clears all stored documents (for test isolation). */
  void clear() {
    store.clear();
  }
}

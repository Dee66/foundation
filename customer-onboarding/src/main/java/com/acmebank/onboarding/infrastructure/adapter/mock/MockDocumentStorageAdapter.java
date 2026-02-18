package com.acmebank.onboarding.infrastructure.adapter.mock;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.acmebank.onboarding.application.port.out.DocumentStorage;
import com.acmebank.onboarding.domain.exception.EntityNotFoundException;

/**
 * In-memory {@link DocumentStorage} for the dev profile. Uses a ConcurrentHashMap instead of S3;
 * data doesn't survive restarts.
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
    store.put(key, data != null ? data.clone() : new byte[0]);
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
    return data.clone();
  }

  @Override
  public void delete(final String storageKey) {
    log.info("MOCK: delete - key={}", storageKey);
    byte[] removed = store.remove(storageKey);
    if (removed == null) {
      // Real S3 adapters throw on missing keys; mirror that behaviour so callers are tested
      // against the real contract rather than silently succeeding.
      throw new EntityNotFoundException("Document", storageKey);
    }
  }

  @Override
  public String generatePresignedUrl(final String storageKey, final Duration expiry) {
    log.info("MOCK: generatePresignedUrl - key={}, expiry={}", storageKey, expiry);
    if (!store.containsKey(storageKey)) {
      log.warn("MOCK: generatePresignedUrl - key does not exist: {}", storageKey);
    }
    return "https://mock-s3.local/" + storageKey + "?expires=" + expiry.toSeconds();
  }

  /** Returns the number of stored documents. Test assertion helper. */
  int size() {
    return store.size();
  }

}

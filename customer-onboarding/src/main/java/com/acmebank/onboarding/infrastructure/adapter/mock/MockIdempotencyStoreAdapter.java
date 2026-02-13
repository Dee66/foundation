package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.IdempotencyStore;
import com.acmebank.onboarding.application.port.out.IdempotencyStore.IdempotencyRecord;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Mock implementation of {@link IdempotencyStore} for local development.
 *
 * <p>Uses a ConcurrentHashMap for thread safety. Not suitable for multi-instance production
 * deployments. Use a database or Redis-backed implementation instead.
 */
@Component
@Profile("dev")
public class MockIdempotencyStoreAdapter implements IdempotencyStore {

  private static final Logger log = LoggerFactory.getLogger(MockIdempotencyStoreAdapter.class);
  private final ConcurrentHashMap<String, IdempotencyRecord> store = new ConcurrentHashMap<>();

  @Override
  public boolean tryStore(final IdempotencyRecord record) {
    IdempotencyRecord existing = store.putIfAbsent(record.key(), record);
    if (existing != null) {
      log.info(
          "MOCK: tryStore - key already exists: key={}, endpoint={}",
          record.key(),
          record.endpoint());
      return false;
    }
    log.info("MOCK: tryStore - stored: key={}, endpoint={}", record.key(), record.endpoint());
    return true;
  }

  @Override
  public Optional<IdempotencyRecord> find(final String key) {
    return Optional.ofNullable(store.get(key));
  }

  @Override
  public void updateResponse(
      final String key,
      final int responseStatus,
      final String responseBody,
      final String requestHash) {
    store.computeIfPresent(
        key,
        (k, existing) ->
            new IdempotencyRecord(
                existing.key(),
                existing.endpoint(),
                existing.method(),
                requestHash,
                responseStatus,
                responseBody,
                existing.createdAt()));
    log.info("MOCK: updateResponse - key={}, status={}", key, responseStatus);
  }

  @Override
  public int deleteExpired(final Instant olderThan) {
    int sizeBefore = store.size();
    store.entrySet().removeIf(entry -> entry.getValue().createdAt().isBefore(olderThan));
    int removed = sizeBefore - store.size();
    log.info("MOCK: deleteExpired - removed {} records older than {}", removed, olderThan);
    return removed;
  }

  /** Returns the current store size (visible for testing). */
  int size() {
    return store.size();
  }

  /** Clears all stored records (for test isolation). */
  void clear() {
    store.clear();
  }
}

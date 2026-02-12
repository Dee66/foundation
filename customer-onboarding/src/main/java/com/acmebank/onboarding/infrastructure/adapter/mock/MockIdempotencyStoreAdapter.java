package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.IdempotencyStore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory idempotency store for development and testing.
 *
 * <p>Uses a ConcurrentHashMap for thread safety. Not suitable for
 * multi-instance production deployments — use a database or Redis-backed
 * implementation instead.</p>
 */
@Component
@Profile("dev")
public class MockIdempotencyStoreAdapter implements IdempotencyStore {

    private static final Logger log = LoggerFactory.getLogger(MockIdempotencyStoreAdapter.class);
    private final ConcurrentHashMap<String, IdempotencyRecord> store = new ConcurrentHashMap<>();

    @Override
    public boolean tryStore(IdempotencyRecord record) {
        IdempotencyRecord existing = store.putIfAbsent(record.key(), record);
        if (existing != null) {
            log.info("Idempotency key already exists: key={}, endpoint={}",
                    record.key(), record.endpoint());
            return false;
        }
        log.debug("Stored idempotency record: key={}, endpoint={}",
                record.key(), record.endpoint());
        return true;
    }

    @Override
    public Optional<IdempotencyRecord> find(String key) {
        return Optional.ofNullable(store.get(key));
    }

    @Override
    public void updateResponse(String key, int responseStatus, String responseBody) {
        store.computeIfPresent(key, (k, existing) ->
                new IdempotencyRecord(
                        existing.key(),
                        existing.endpoint(),
                        existing.method(),
                        existing.requestHash(),
                        responseStatus,
                        responseBody,
                        existing.createdAt()
                ));
        log.debug("Updated idempotency response: key={}, status={}", key, responseStatus);
    }

    @Override
    public int deleteExpired(Instant olderThan) {
        int[] count = {0};
        store.entrySet().removeIf(entry -> {
            boolean expired = entry.getValue().createdAt().isBefore(olderThan);
            if (expired) {
                count[0]++;
            }
            return expired;
        });
        log.debug("Deleted {} expired idempotency records older than {}", count[0], olderThan);
        return count[0];
    }

    /** Returns the current store size for test assertions. */
    public int size() {
        return store.size();
    }

    /** Clears all stored records. Call in test setup. */
    public void clear() {
        store.clear();
    }
}

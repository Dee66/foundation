package com.acmebank.onboarding.application.port.out;

import java.time.Instant;
import java.util.Optional;

/**
 * Outbound port for storing and checking idempotency keys.
 *
 * <p>Prevents duplicate processing of the same request. Clients include an
 * idempotency key in the request header; the backend checks if the key has
 * been seen before and returns the cached response if so.</p>
 *
 * <p>Implementations may use a database table, Redis, or any key-value store.</p>
 */
public interface IdempotencyStore {

    /**
     * Stores an idempotency record. Returns false if the key already exists
     * (indicating a duplicate request).
     *
     * @param record the idempotency record to store
     * @return true if stored successfully (first request), false if duplicate
     */
    boolean tryStore(IdempotencyRecord record);

    /**
     * Retrieves a previously stored idempotency record.
     *
     * @param key the idempotency key
     * @return the record if found, empty if not
     */
    Optional<IdempotencyRecord> find(String key);

    /**
     * Updates the response for an existing idempotency record.
     * Called after the operation completes to cache the response.
     *
     * @param key            the idempotency key
     * @param responseStatus HTTP status code of the response
     * @param responseBody   serialized response body
     */
    void updateResponse(String key, int responseStatus, String responseBody);

    /**
     * Removes expired idempotency records. Called by a scheduled cleanup job.
     *
     * @param olderThan delete records created before this timestamp
     * @return number of records deleted
     */
    int deleteExpired(Instant olderThan);

    /**
     * Record representing a stored idempotency key with its associated response.
     *
     * @param key            unique idempotency key (from client header)
     * @param endpoint       API endpoint path
     * @param method         HTTP method
     * @param requestHash    hash of the request body (to detect conflicting requests)
     * @param responseStatus cached response status (null while processing)
     * @param responseBody   cached response body (null while processing)
     * @param createdAt      when the record was created
     */
    record IdempotencyRecord(
            String key,
            String endpoint,
            String method,
            String requestHash,
            Integer responseStatus,
            String responseBody,
            Instant createdAt
    ) {
        /** Creates a new in-progress record (no response yet). */
        public static IdempotencyRecord inProgress(String key, String endpoint,
                                                     String method, String requestHash) {
            return new IdempotencyRecord(key, endpoint, method, requestHash,
                    null, null, Instant.now());
        }
    }
}

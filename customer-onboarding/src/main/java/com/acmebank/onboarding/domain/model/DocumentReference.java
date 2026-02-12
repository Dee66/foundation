package com.acmebank.onboarding.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Value object representing a reference to a stored document.
 *
 * <p>Immutable pointer to a document in external storage (S3, etc.).
 * Used throughout the domain to refer to documents without coupling
 * to storage implementation details.</p>
 *
 * @param storageKey unique key identifying the document in storage
 * @param bucket     storage bucket/container name
 * @param region     storage region (e.g., "af-south-1")
 */
public record DocumentReference(
        String storageKey,
        String bucket,
        String region
) {
    public DocumentReference {
        Objects.requireNonNull(storageKey, "storageKey must not be null");
        Objects.requireNonNull(bucket, "bucket must not be null");
        Objects.requireNonNull(region, "region must not be null");
        if (storageKey.isBlank()) {
            throw new IllegalArgumentException("storageKey must not be blank");
        }
    }

    /**
     * Creates a reference with a generated UUID-based storage key.
     *
     * @param bucket the storage bucket
     * @param region the storage region
     * @return new document reference with a UUID storage key
     */
    public static DocumentReference generate(String bucket, String region) {
        return new DocumentReference(UUID.randomUUID().toString(), bucket, region);
    }
}

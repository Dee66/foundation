package com.acmebank.onboarding.domain.exception;

/**
 * Thrown when a storage operation exceeds the allowed quota.
 */
public class StorageQuotaExceededException extends DomainException {

    private final long currentSizeBytes;
    private final long maxSizeBytes;

    public StorageQuotaExceededException(long currentSizeBytes, long maxSizeBytes) {
        super("STORAGE_QUOTA_EXCEEDED",
                String.format("Storage quota exceeded: %d bytes exceeds maximum of %d bytes",
                        currentSizeBytes, maxSizeBytes));
        this.currentSizeBytes = currentSizeBytes;
        this.maxSizeBytes = maxSizeBytes;
    }

    public long getCurrentSizeBytes() {
        return currentSizeBytes;
    }

    public long getMaxSizeBytes() {
        return maxSizeBytes;
    }
}

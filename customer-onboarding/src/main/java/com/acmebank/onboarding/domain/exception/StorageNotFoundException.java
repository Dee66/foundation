package com.acmebank.onboarding.domain.exception;

/**
 * Thrown when a requested resource cannot be found in external storage.
 */
public class StorageNotFoundException extends DomainException {

    private final String storageKey;

    public StorageNotFoundException(String storageKey) {
        super("STORAGE_NOT_FOUND",
                "Document not found for storage key: " + maskKey(storageKey));
        this.storageKey = storageKey;
    }

    public StorageNotFoundException(String storageKey, Throwable cause) {
        super("STORAGE_NOT_FOUND",
                "Document not found for storage key: " + maskKey(storageKey), cause);
        this.storageKey = storageKey;
    }

    public String getStorageKey() {
        return storageKey;
    }

    private static String maskKey(String key) {
        if (key == null || key.length() <= 8) {
            return "***";
        }
        return key.substring(0, 4) + "..." + key.substring(key.length() - 4);
    }
}

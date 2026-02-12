package com.acmebank.onboarding.application.port.out;

import java.time.Duration;
import java.util.Map;

public interface DocumentStorage {
    String upload(byte[] data, String contentType, Map<String, String> metadata);
    byte[] download(String storageKey);
    void delete(String storageKey);
    String generatePresignedUrl(String storageKey, Duration expiry);
}

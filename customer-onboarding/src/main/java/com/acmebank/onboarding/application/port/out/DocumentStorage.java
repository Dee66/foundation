package com.acmebank.onboarding.application.port.out;

import java.time.Duration;
import java.util.Map;

/**
 * Outbound port for document storage (e.g. AWS S3).
 *
 * <p>Handles upload, download, deletion, and pre-signed URL generation for customer documents such
 * as ID copies, proof of address, and selfies. Implementations must be thread-safe.
 */
public interface DocumentStorage {

  /**
   * Uploads a document and returns its storage key.
   *
   * @param data the document bytes
   * @param contentType MIME type (e.g. {@code application/pdf}, {@code image/jpeg})
   * @param metadata key-value metadata to store alongside the document
   * @return unique storage key for retrieval
   */
  String upload(byte[] data, String contentType, Map<String, String> metadata);

  /**
   * Downloads a document by its storage key.
   *
   * @param storageKey the key returned by {@link #upload}
   * @return the document bytes
   */
  byte[] download(String storageKey);

  /**
   * Permanently deletes a document by its storage key.
   *
   * @param storageKey the key returned by {@link #upload}
   */
  void delete(String storageKey);

  /**
   * Generates a time-limited pre-signed URL for direct client download.
   *
   * @param storageKey the key returned by {@link #upload}
   * @param expiry how long the URL remains valid
   * @return the pre-signed URL string
   */
  String generatePresignedUrl(String storageKey, Duration expiry);
}

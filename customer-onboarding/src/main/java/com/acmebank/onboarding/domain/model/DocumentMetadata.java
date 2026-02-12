package com.acmebank.onboarding.domain.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Value object containing metadata about a stored document.
 *
 * <p>Captures file characteristics without the actual file content.
 * Used for validation, audit, and display purposes.</p>
 *
 * @param filename    original filename as uploaded
 * @param contentType MIME type (e.g., "application/pdf", "image/jpeg")
 * @param sizeBytes   file size in bytes
 * @param checksum    SHA-256 hex checksum for integrity verification
 * @param uploadedAt  timestamp when the document was uploaded
 */
public record DocumentMetadata(
        String filename,
        String contentType,
        long sizeBytes,
        String checksum,
        Instant uploadedAt
) {
    /** Maximum allowed document size: 10 MB. Configurable via properties later. */
    public static final long MAX_SIZE_BYTES = 10L * 1024 * 1024;

    public DocumentMetadata {
        Objects.requireNonNull(filename, "filename must not be null");
        Objects.requireNonNull(contentType, "contentType must not be null");
        Objects.requireNonNull(checksum, "checksum must not be null");
        Objects.requireNonNull(uploadedAt, "uploadedAt must not be null");
        if (filename.isBlank()) {
            throw new IllegalArgumentException("filename must not be blank");
        }
        if (contentType.isBlank()) {
            throw new IllegalArgumentException("contentType must not be blank");
        }
        if (sizeBytes <= 0) {
            throw new IllegalArgumentException("sizeBytes must be positive");
        }
    }
}

package com.acmebank.onboarding.infrastructure.validation;

import com.acmebank.onboarding.application.port.in.FileValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Validates that uploaded files do not exceed the maximum allowed size.
 *
 * <p>The max size is configurable — default is 10 MB. Will be made
 * configurable via {@code @ConfigurationProperties} when file upload
 * properties are defined.</p>
 */
public class FileSizeValidator implements FileValidator {

    private static final Logger log = LoggerFactory.getLogger(FileSizeValidator.class);
    private final long maxSizeBytes;

    public FileSizeValidator(long maxSizeBytes) {
        if (maxSizeBytes <= 0) {
            throw new IllegalArgumentException("maxSizeBytes must be positive");
        }
        this.maxSizeBytes = maxSizeBytes;
    }

    @Override
    public ValidationResult validate(byte[] data, String filename, String contentType) {
        if (data == null || data.length == 0) {
            return ValidationResult.rejected("FILE_EMPTY", "File is empty");
        }
        if (data.length > maxSizeBytes) {
            log.warn("File size {} bytes exceeds maximum {} bytes for file: {}",
                    data.length, maxSizeBytes, filename);
            return ValidationResult.rejected("FILE_TOO_LARGE",
                    String.format("File size %d bytes exceeds maximum %d bytes",
                            data.length, maxSizeBytes));
        }
        return ValidationResult.ok();
    }
}

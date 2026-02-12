package com.acmebank.onboarding.infrastructure.validation;

import com.acmebank.onboarding.application.port.in.FileValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * Validates that uploaded files have an allowed content type.
 *
 * <p>The allowed types will be configured per use case once the domain
 * model is defined (e.g., ID documents may allow PDF/JPEG, selfies
 * may only allow JPEG/PNG).</p>
 */
public class ContentTypeValidator implements FileValidator {

    private static final Logger log = LoggerFactory.getLogger(ContentTypeValidator.class);
    private final Set<String> allowedContentTypes;

    public ContentTypeValidator(Set<String> allowedContentTypes) {
        if (allowedContentTypes == null || allowedContentTypes.isEmpty()) {
            throw new IllegalArgumentException("allowedContentTypes must not be empty");
        }
        this.allowedContentTypes = Set.copyOf(allowedContentTypes);
    }

    @Override
    public ValidationResult validate(byte[] data, String filename, String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return ValidationResult.rejected("CONTENT_TYPE_MISSING",
                    "Content type is required");
        }
        String normalized = contentType.strip().toLowerCase();
        if (!allowedContentTypes.contains(normalized)) {
            log.warn("Content type '{}' not allowed for file: {}. Allowed: {}",
                    contentType, filename, allowedContentTypes);
            return ValidationResult.rejected("CONTENT_TYPE_NOT_ALLOWED",
                    "Content type '" + contentType + "' is not allowed. Allowed: "
                            + allowedContentTypes);
        }
        return ValidationResult.ok();
    }
}

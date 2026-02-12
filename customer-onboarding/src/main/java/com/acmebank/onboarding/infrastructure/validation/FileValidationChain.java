package com.acmebank.onboarding.infrastructure.validation;

import com.acmebank.onboarding.application.port.in.FileValidator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.List;

/**
 * Composite file validator that runs a chain of {@link FileValidator}s in order.
 *
 * <p>Stops at the first failure (fail-fast). This is the entry point for
 * application services to validate files before storage:</p>
 * <pre>{@code
 * FileValidationChain chain = new FileValidationChain(List.of(
 *     new FileSizeValidator(10 * 1024 * 1024),
 *     new ContentTypeValidator(Set.of("application/pdf", "image/jpeg")),
 *     new VirusScanValidator(virusScanner)
 * ));
 *
 * FileValidator.ValidationResult result = chain.validate(data, filename, contentType);
 * if (!result.valid()) { throw ... }
 * }</pre>
 */
public class FileValidationChain implements FileValidator {

    private static final Logger log = LoggerFactory.getLogger(FileValidationChain.class);
    private final List<FileValidator> validators;

    public FileValidationChain(List<FileValidator> validators) {
        if (validators == null || validators.isEmpty()) {
            throw new IllegalArgumentException("validators must not be empty");
        }
        this.validators = Collections.unmodifiableList(validators);
    }

    /**
     * Runs all validators in order. Returns the first failure, or OK if all pass.
     */
    @Override
    public ValidationResult validate(byte[] data, String filename, String contentType) {
        for (FileValidator validator : validators) {
            ValidationResult result = validator.validate(data, filename, contentType);
            if (!result.valid()) {
                log.debug("File validation failed at {}: code={}, reason={}",
                        validator.getClass().getSimpleName(), result.code(), result.reason());
                return result;
            }
        }
        log.debug("File validation passed all {} validators for: {}",
                validators.size(), filename);
        return ValidationResult.ok();
    }
}

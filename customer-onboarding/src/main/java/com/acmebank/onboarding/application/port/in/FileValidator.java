package com.acmebank.onboarding.application.port.in;

/**
 * Validates uploaded file content before storage.
 *
 * <p>Implementations form a chain of responsibility: size check → content type
 * check → virus scan → magic byte validation. Each validator can reject the
 * file with a specific reason.</p>
 *
 * <p>The chain is assembled by {@code FileValidationChain} in the infrastructure
 * layer, keeping domain validation logic decoupled from wiring.</p>
 */
public interface FileValidator {

    /**
     * Validates file content.
     *
     * @param data        raw file bytes
     * @param filename    original filename
     * @param contentType declared MIME type
     * @return validation result
     */
    ValidationResult validate(byte[] data, String filename, String contentType);

    /**
     * Result of a single file validation step.
     *
     * @param valid   true if the file passed this validation step
     * @param reason  human-readable reason if invalid, null if valid
     * @param code    machine-readable error code if invalid, null if valid
     */
    record ValidationResult(boolean valid, String reason, String code) {

        /** Creates a passing validation result. */
        public static ValidationResult ok() {
            return new ValidationResult(true, null, null);
        }

        /** Creates a failing validation result. */
        public static ValidationResult rejected(String code, String reason) {
            return new ValidationResult(false, reason, code);
        }
    }
}

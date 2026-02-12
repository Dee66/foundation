package com.acmebank.onboarding.domain.exception;

/**
 * Base class for domain-level exceptions.
 *
 * <p>Domain exceptions represent violations of business rules or domain
 * invariants. They carry a machine-readable error code for API translation.</p>
 *
 * <p>Error handling strategy will be finalized in ADR-002. This hierarchy
 * provides the scaffolding regardless of whether we use exceptions,
 * {@code Result<T>}, or a hybrid approach.</p>
 */
public abstract class DomainException extends RuntimeException {

    private final String errorCode;

    protected DomainException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    protected DomainException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    /**
     * Machine-readable error code (e.g., "STORAGE_NOT_FOUND", "IDENTITY_TIMEOUT").
     *
     * @return the error code, never null
     */
    public String getErrorCode() {
        return errorCode;
    }
}

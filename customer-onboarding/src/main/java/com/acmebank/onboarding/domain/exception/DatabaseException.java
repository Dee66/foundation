package com.acmebank.onboarding.domain.exception;

/**
 * Thrown when a persistence operation fails due to infrastructure issues.
 *
 * <p>Wraps low-level database errors (connection failures, constraint violations,
 * deadlocks) into a domain-level exception. Translates to HTTP 500 or 503
 * depending on whether the error is transient.</p>
 */
public class DatabaseException extends DomainException {

    private final boolean transientFailure;

    /**
     * Constructs a database exception.
     *
     * @param message          description of the failure
     * @param cause            the underlying database exception
     * @param transientFailure true if the error is likely temporary (e.g., connection timeout)
     */
    public DatabaseException(String message, Throwable cause, boolean transientFailure) {
        super("DATABASE_ERROR", message, cause);
        this.transientFailure = transientFailure;
    }

    /**
     * Constructs a non-transient database exception.
     *
     * @param message description of the failure
     * @param cause   the underlying database exception
     */
    public DatabaseException(String message, Throwable cause) {
        this(message, cause, false);
    }

    /**
     * Returns whether this failure is likely transient and retryable.
     *
     * @return true if the operation may succeed on retry
     */
    public boolean isTransientFailure() {
        return transientFailure;
    }
}

package com.acmebank.onboarding.domain.exception;

import java.util.Objects;

/**
 * Base class for domain-level exceptions.
 *
 * <p>Domain exceptions represent violations of business rules or domain invariants. They carry a
 * machine-readable error code for API translation.
 *
 * <p>Error handling strategy will be finalized in ADR-002. This hierarchy provides the scaffolding
 * regardless of whether we use exceptions, {@code Result<T>}, or a hybrid approach.
 */
public abstract class DomainException extends RuntimeException {

  private final String errorCode;

  protected DomainException(String errorCode, String message) {
    super(message);
    this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
  }

  protected DomainException(String errorCode, String message, Throwable cause) {
    super(message, cause);
    this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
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

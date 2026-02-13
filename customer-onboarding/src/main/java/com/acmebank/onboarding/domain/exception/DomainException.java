package com.acmebank.onboarding.domain.exception;

import java.util.Objects;

/**
 * Base class for domain-level exceptions.
 *
 * <p>Domain exceptions represent violations of business rules or domain invariants. They carry a
 * machine-readable error code for API translation (see ADR-002).
 */
public abstract sealed class DomainException extends RuntimeException
    permits EntityNotFoundException {

  private final String errorCode;

  protected DomainException(String errorCode, String message) {
    super(Objects.requireNonNull(message, "message must not be null"));
    this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
  }

  protected DomainException(String errorCode, String message, Throwable cause) {
    super(Objects.requireNonNull(message, "message must not be null"), cause);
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

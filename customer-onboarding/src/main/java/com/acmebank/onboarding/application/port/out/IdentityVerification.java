package com.acmebank.onboarding.application.port.out;

import java.time.Instant;

/**
 * Identity verification via the DHA national population register.
 *
 * <p>Expect intermittent DHA downtime — implementations need circuit breakers and retries. Every
 * verification attempt must be audit-logged with a correlation ID.
 */
public interface IdentityVerification {

  /**
   * Verifies a customer's identity against the national identity database.
   *
   * @param idNumber the South African ID number (13 digits)
   * @return the verification result
   */
  VerificationResult verifyIdentity(String idNumber);

  /**
   * Checks the current availability of the identity verification provider.
   *
   * <p>Useful for health checks and circuit breaker state monitoring. Implementations should not
   * cache this result aggressively.
   *
   * @return the health status of the provider
   */
  HealthStatus checkProviderHealth();

  /**
   * Result of an identity verification request.
   *
   * @param verified whether the identity was positively verified
   * @param status the detailed verification outcome
   * @param referenceNumber provider-assigned reference for audit trail
   */
  record VerificationResult(boolean verified, VerificationStatus status, String referenceNumber) {}

  /**
   * Health status of the identity verification provider.
   *
   * @param available whether the provider is currently accepting requests
   * @param providerName name of the identity provider (e.g., "DHA")
   * @param lastChecked when the health was last assessed
   */
  record HealthStatus(boolean available, String providerName, Instant lastChecked) {}

  /** Possible outcomes of a verification request. */
  enum VerificationStatus {
    /** Identity positively verified against national database. */
    VERIFIED,
    /** ID number not found in the national database. */
    NOT_FOUND,
    /** ID number belongs to a deceased individual. */
    DECEASED,
    /** The verification provider is currently unavailable. */
    PROVIDER_UNAVAILABLE,
    /** The verification request timed out. */
    TIMEOUT,
    /** An unexpected error occurred during verification. */
    ERROR
  }
}

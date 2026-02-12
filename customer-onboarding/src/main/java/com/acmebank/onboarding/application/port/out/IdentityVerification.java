package com.acmebank.onboarding.application.port.out;

import java.time.Instant;

/**
 * Port for verifying customer identity against national identity providers.
 *
 * <p>The primary implementation will integrate with the Department of Home Affairs (DHA) API.
 * Due to known reliability issues with the DHA API, implementations should be designed for
 * asynchronous processing with appropriate retry and circuit breaker patterns.</p>
 *
 * <p><strong>Implementation considerations:</strong></p>
 * <ul>
 *   <li>DHA API is known for intermittent availability — use circuit breaker (Resilience4j)</li>
 *   <li>Consider SNS→SQS pattern for reliable processing when provider is degraded</li>
 *   <li>Requests must be idempotent (same ID number → same result if unchanged)</li>
 *   <li>Successful verifications may be cached with a TTL appropriate for FICA compliance</li>
 *   <li>All verification attempts must be audit-logged with correlation IDs</li>
 * </ul>
 *
 * @see BiometricVerification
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
     * <p>Useful for health checks and circuit breaker state monitoring.
     * Implementations should not cache this result aggressively.</p>
     *
     * @return the health status of the provider
     */
    HealthStatus checkProviderHealth();

    /**
     * Result of an identity verification request.
     *
     * @param verified     whether the identity was positively verified
     * @param status       the detailed verification outcome
     * @param referenceNumber provider-assigned reference for audit trail
     */
    record VerificationResult(
            boolean verified,
            VerificationStatus status,
            String referenceNumber
    ) {}

    /**
     * Health status of the identity verification provider.
     *
     * @param available    whether the provider is currently accepting requests
     * @param providerName name of the identity provider (e.g., "DHA")
     * @param lastChecked  when the health was last assessed
     */
    record HealthStatus(
            boolean available,
            String providerName,
            Instant lastChecked
    ) {}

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

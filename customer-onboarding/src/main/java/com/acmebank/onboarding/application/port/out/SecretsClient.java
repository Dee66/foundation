package com.acmebank.onboarding.application.port.out;

import java.util.Optional;

/**
 * Port for retrieving secrets from an external store (AWS Secrets Manager, Vault, etc.).
 *
 * Naming convention: {environment}/{service}/{secret-name}
 * Example: prod/customer-onboarding/db-password
 */
public interface SecretsClient {

    /**
     * Retrieves a secret value by name.
     *
     * @param secretName fully qualified secret name
     * @return the secret value, or empty if not found
     */
    Optional<String> getSecret(String secretName);

    /**
     * Retrieves a secret, throwing if not found.
     */
    default String getSecretOrThrow(String secretName) {
        return getSecret(secretName)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Secret not found: " + secretName));
    }

    /** Checks whether a secret exists without retrieving its value. */
    default boolean secretExists(String secretName) {
        return getSecret(secretName).isPresent();
    }
}

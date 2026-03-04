package com.acmebank.onboarding.application.port.out;

import java.util.Optional;

/**
 * Reads secrets from AWS Secrets Manager, Vault, or similar vaults.
 *
 * <p>Key naming convention: {@code {environment}/{service}/{secret-name}}, e.g. {@code
 * prod/customer-onboarding/db-password}.
 */
@FunctionalInterface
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
   *
   * @param secretName fully qualified secret name
   * @return the secret value
   * @throws IllegalStateException if the secret does not exist
   */
  default String getSecretOrThrow(String secretName) {
    return getSecret(secretName)
        .orElseThrow(
            () -> new IllegalStateException("Required secret not available: " + secretName));
  }

  /**
   * Checks whether a secret exists without retrieving its value.
   *
   * @param secretName fully qualified secret name
   * @return {@code true} if the secret exists
   */
  default boolean secretExists(String secretName) {
    return getSecret(secretName).isPresent();
  }
}

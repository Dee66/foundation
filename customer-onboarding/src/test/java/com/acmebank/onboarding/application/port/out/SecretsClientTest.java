package com.acmebank.onboarding.application.port.out;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("SecretsClient")
class SecretsClientTest {

    private final SecretsClient client = secretName -> switch (secretName) {
        case "prod/customer-onboarding/db-password" -> Optional.of("s3cret");
        case "prod/customer-onboarding/api-key" -> Optional.of("key-123");
        default -> Optional.empty();
    };

    @Test
    @DisplayName("getSecret_existingSecret_returnsValue")
    void getSecret_existingSecret_returnsValue() {
        Optional<String> result = client.getSecret("prod/customer-onboarding/db-password");

        assertThat(result).isPresent().contains("s3cret");
    }

    @Test
    @DisplayName("getSecret_nonExistentSecret_returnsEmpty")
    void getSecret_nonExistentSecret_returnsEmpty() {
        Optional<String> result = client.getSecret("prod/customer-onboarding/missing");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("getSecretOrThrow_existingSecret_returnsValue")
    void getSecretOrThrow_existingSecret_returnsValue() {
        String result = client.getSecretOrThrow("prod/customer-onboarding/api-key");

        assertThat(result).isEqualTo("key-123");
    }

    @Test
    @DisplayName("getSecretOrThrow_nonExistentSecret_throwsException")
    void getSecretOrThrow_nonExistentSecret_throwsException() {
        assertThatThrownBy(() -> client.getSecretOrThrow("prod/missing"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Secret not found: prod/missing");
    }

    @Test
    @DisplayName("secretExists_existingSecret_returnsTrue")
    void secretExists_existingSecret_returnsTrue() {
        assertThat(client.secretExists("prod/customer-onboarding/db-password")).isTrue();
    }

    @Test
    @DisplayName("secretExists_nonExistentSecret_returnsFalse")
    void secretExists_nonExistentSecret_returnsFalse() {
        assertThat(client.secretExists("prod/customer-onboarding/missing")).isFalse();
    }
}

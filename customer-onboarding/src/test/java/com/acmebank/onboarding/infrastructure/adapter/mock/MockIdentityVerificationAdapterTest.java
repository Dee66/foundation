package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.application.port.out.IdentityVerification.HealthStatus;
import com.acmebank.onboarding.application.port.out.IdentityVerification.VerificationResult;
import com.acmebank.onboarding.application.port.out.IdentityVerification.VerificationStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests for {@link MockIdentityVerificationAdapter}.
 */
@DisplayName("MockIdentityVerificationAdapter")
class MockIdentityVerificationAdapterTest {

    private MockIdentityVerificationAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new MockIdentityVerificationAdapter();
    }

    @Test
    @DisplayName("verifyIdentity returns VERIFIED for normal ID numbers")
    void verifyIdentity_normalId_verified() {
        VerificationResult result = adapter.verifyIdentity("9901015800087");

        assertThat(result.verified()).isTrue();
        assertThat(result.status()).isEqualTo(VerificationStatus.VERIFIED);
        assertThat(result.referenceNumber()).startsWith("MOCK-OK-");
    }

    @Test
    @DisplayName("verifyIdentity returns NOT_FOUND for IDs ending in 0000")
    void verifyIdentity_endsWith0000_notFound() {
        VerificationResult result = adapter.verifyIdentity("9901015800000");

        assertThat(result.verified()).isFalse();
        assertThat(result.status()).isEqualTo(VerificationStatus.NOT_FOUND);
        assertThat(result.referenceNumber()).startsWith("MOCK-NF-");
    }

    @Test
    @DisplayName("verifyIdentity returns DECEASED for IDs ending in 9999")
    void verifyIdentity_endsWith9999_deceased() {
        VerificationResult result = adapter.verifyIdentity("9901015809999");

        assertThat(result.verified()).isFalse();
        assertThat(result.status()).isEqualTo(VerificationStatus.DECEASED);
        assertThat(result.referenceNumber()).startsWith("MOCK-DC-");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1234567890123", "0011115800088", "8807075600085"})
    @DisplayName("verifyIdentity returns VERIFIED for various normal IDs")
    void verifyIdentity_variousNormalIds_verified(String idNumber) {
        VerificationResult result = adapter.verifyIdentity(idNumber);

        assertThat(result.verified()).isTrue();
        assertThat(result.status()).isEqualTo(VerificationStatus.VERIFIED);
    }

    @Test
    @DisplayName("checkProviderHealth returns available")
    void checkProviderHealth_returnsAvailable() {
        HealthStatus health = adapter.checkProviderHealth();

        assertThat(health.available()).isTrue();
        assertThat(health.providerName()).contains("MOCK");
        assertThat(health.lastChecked()).isNotNull();
    }
}

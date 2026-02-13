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
    assertThat(result.referenceNumber()).isEqualTo("MOCK-OK-0087");
  }

  @Test
  @DisplayName("verifyIdentity returns NOT_FOUND for IDs ending in 0000")
  void verifyIdentity_endsWith0000_notFound() {
    VerificationResult result = adapter.verifyIdentity("9901015800000");

    assertThat(result.verified()).isFalse();
    assertThat(result.status()).isEqualTo(VerificationStatus.NOT_FOUND);
    assertThat(result.referenceNumber()).isEqualTo("MOCK-NF-0000");
  }

  @Test
  @DisplayName("verifyIdentity returns DECEASED for IDs ending in 9999")
  void verifyIdentity_endsWith9999_deceased() {
    VerificationResult result = adapter.verifyIdentity("9901015809999");

    assertThat(result.verified()).isFalse();
    assertThat(result.status()).isEqualTo(VerificationStatus.DECEASED);
    assertThat(result.referenceNumber()).isEqualTo("MOCK-DC-9999");
  }

  @Test
  @DisplayName("verifyIdentity returns PROVIDER_UNAVAILABLE for IDs ending in 8888")
  void verifyIdentity_endsWith8888_providerUnavailable() {
    VerificationResult result = adapter.verifyIdentity("9901015808888");

    assertThat(result.verified()).isFalse();
    assertThat(result.status()).isEqualTo(VerificationStatus.PROVIDER_UNAVAILABLE);
    assertThat(result.referenceNumber()).isEqualTo("MOCK-PU-8888");
  }

  @Test
  @DisplayName("verifyIdentity returns TIMEOUT for IDs ending in 7777")
  void verifyIdentity_endsWith7777_timeout() {
    VerificationResult result = adapter.verifyIdentity("9901015807777");

    assertThat(result.verified()).isFalse();
    assertThat(result.status()).isEqualTo(VerificationStatus.TIMEOUT);
    assertThat(result.referenceNumber()).isEqualTo("MOCK-TO-7777");
  }

  @Test
  @DisplayName("verifyIdentity returns ERROR for IDs ending in 6666")
  void verifyIdentity_endsWith6666_error() {
    VerificationResult result = adapter.verifyIdentity("9901015806666");

    assertThat(result.verified()).isFalse();
    assertThat(result.status()).isEqualTo(VerificationStatus.ERROR);
    assertThat(result.referenceNumber()).isEqualTo("MOCK-ERR-6666");
  }

  @Test
  @DisplayName("verifyIdentity handles null ID gracefully")
  void verifyIdentity_nullId_returnsError() {
    VerificationResult result = adapter.verifyIdentity(null);

    assertThat(result.verified()).isFalse();
    assertThat(result.status()).isEqualTo(VerificationStatus.ERROR);
    assertThat(result.referenceNumber()).isEqualTo("MOCK-ERR-null");
  }

  @ParameterizedTest
  @ValueSource(strings = {"1234567890123", "0011115800088", "8807075600085"})
  @DisplayName("verifyIdentity returns VERIFIED for various normal IDs")
  void verifyIdentity_variousNormalIds_verified(String idNumber) {
    VerificationResult result = adapter.verifyIdentity(idNumber);

    assertThat(result.verified()).isTrue();
    assertThat(result.status()).isEqualTo(VerificationStatus.VERIFIED);
  }

}

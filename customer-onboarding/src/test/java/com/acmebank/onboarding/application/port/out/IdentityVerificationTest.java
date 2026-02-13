package com.acmebank.onboarding.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("IdentityVerification")
class IdentityVerificationTest {

  @Nested
  @DisplayName("VerificationStatus")
  class VerificationStatusTest {

    @Test
    @DisplayName("values_allExpectedStatuses_exist")
    void values_allExpectedStatuses_exist() {
      var statuses = IdentityVerification.VerificationStatus.values();

      assertThat(statuses)
          .containsExactlyInAnyOrder(
              IdentityVerification.VerificationStatus.VERIFIED,
              IdentityVerification.VerificationStatus.NOT_FOUND,
              IdentityVerification.VerificationStatus.DECEASED,
              IdentityVerification.VerificationStatus.PROVIDER_UNAVAILABLE,
              IdentityVerification.VerificationStatus.TIMEOUT,
              IdentityVerification.VerificationStatus.ERROR);
    }

    @Test
    @DisplayName("valueOf_validName_returnsStatus")
    void valueOf_validName_returnsStatus() {
      assertThat(IdentityVerification.VerificationStatus.valueOf("VERIFIED"))
          .isEqualTo(IdentityVerification.VerificationStatus.VERIFIED);
      assertThat(IdentityVerification.VerificationStatus.valueOf("PROVIDER_UNAVAILABLE"))
          .isEqualTo(IdentityVerification.VerificationStatus.PROVIDER_UNAVAILABLE);
    }
  }
}

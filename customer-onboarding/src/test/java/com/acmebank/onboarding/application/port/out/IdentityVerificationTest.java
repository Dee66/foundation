package com.acmebank.onboarding.application.port.out;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("IdentityVerification")
class IdentityVerificationTest {

    @Nested
    @DisplayName("VerificationResult")
    class VerificationResultTest {

        @Test
        @DisplayName("construction_verified_preservesAllFields")
        void construction_verified_preservesAllFields() {
            var result = new IdentityVerification.VerificationResult(
                    true,
                    IdentityVerification.VerificationStatus.VERIFIED,
                    "DHA-REF-001"
            );

            assertThat(result.verified()).isTrue();
            assertThat(result.status()).isEqualTo(IdentityVerification.VerificationStatus.VERIFIED);
            assertThat(result.referenceNumber()).isEqualTo("DHA-REF-001");
        }

        @Test
        @DisplayName("construction_providerUnavailable_preservesAllFields")
        void construction_providerUnavailable_preservesAllFields() {
            var result = new IdentityVerification.VerificationResult(
                    false,
                    IdentityVerification.VerificationStatus.PROVIDER_UNAVAILABLE,
                    null
            );

            assertThat(result.verified()).isFalse();
            assertThat(result.status()).isEqualTo(IdentityVerification.VerificationStatus.PROVIDER_UNAVAILABLE);
            assertThat(result.referenceNumber()).isNull();
        }

        @Test
        @DisplayName("equality_sameFields_areEqual")
        void equality_sameFields_areEqual() {
            var a = new IdentityVerification.VerificationResult(
                    true, IdentityVerification.VerificationStatus.VERIFIED, "REF-1");
            var b = new IdentityVerification.VerificationResult(
                    true, IdentityVerification.VerificationStatus.VERIFIED, "REF-1");

            assertThat(a).isEqualTo(b);
            assertThat(a.hashCode()).isEqualTo(b.hashCode());
        }
    }

    @Nested
    @DisplayName("HealthStatus")
    class HealthStatusTest {

        @Test
        @DisplayName("construction_available_preservesAllFields")
        void construction_available_preservesAllFields() {
            Instant now = Instant.now();
            var status = new IdentityVerification.HealthStatus(true, "DHA", now);

            assertThat(status.available()).isTrue();
            assertThat(status.providerName()).isEqualTo("DHA");
            assertThat(status.lastChecked()).isEqualTo(now);
        }

        @Test
        @DisplayName("construction_unavailable_preservesAllFields")
        void construction_unavailable_preservesAllFields() {
            Instant now = Instant.now();
            var status = new IdentityVerification.HealthStatus(false, "DHA", now);

            assertThat(status.available()).isFalse();
        }
    }

    @Nested
    @DisplayName("VerificationStatus")
    class VerificationStatusTest {

        @Test
        @DisplayName("values_allExpectedStatuses_exist")
        void values_allExpectedStatuses_exist() {
            var statuses = IdentityVerification.VerificationStatus.values();

            assertThat(statuses).containsExactlyInAnyOrder(
                    IdentityVerification.VerificationStatus.VERIFIED,
                    IdentityVerification.VerificationStatus.NOT_FOUND,
                    IdentityVerification.VerificationStatus.DECEASED,
                    IdentityVerification.VerificationStatus.PROVIDER_UNAVAILABLE,
                    IdentityVerification.VerificationStatus.TIMEOUT,
                    IdentityVerification.VerificationStatus.ERROR
            );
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

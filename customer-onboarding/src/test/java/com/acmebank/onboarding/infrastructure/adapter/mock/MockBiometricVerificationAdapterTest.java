package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.application.port.out.BiometricVerification.FaceDetectionResult;
import com.acmebank.onboarding.application.port.out.BiometricVerification.LivenessResult;
import com.acmebank.onboarding.application.port.out.BiometricVerification.VerificationResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link MockBiometricVerificationAdapter}.
 */
@DisplayName("MockBiometricVerificationAdapter")
class MockBiometricVerificationAdapterTest {

    private MockBiometricVerificationAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new MockBiometricVerificationAdapter();
    }

    @Test
    @DisplayName("verifyFaceMatch returns matched result")
    void verifyFaceMatch_returnsMatched() {
        VerificationResult result = adapter.verifyFaceMatch(new byte[100], new byte[200]);

        assertThat(result.matched()).isTrue();
        assertThat(result.confidence()).isGreaterThan(0.9);
        assertThat(result.reason()).containsIgnoringCase("mock");
    }

    @Test
    @DisplayName("verifyFaceMatch handles null inputs")
    void verifyFaceMatch_handlesNullInputs() {
        VerificationResult result = adapter.verifyFaceMatch(null, null);

        assertThat(result.matched()).isTrue();
    }

    @Test
    @DisplayName("detectLiveness returns live result")
    void detectLiveness_returnsLive() {
        LivenessResult result = adapter.detectLiveness(new byte[50]);

        assertThat(result.isLive()).isTrue();
        assertThat(result.confidence()).isGreaterThan(0.9);
    }

    @Test
    @DisplayName("detectFaces returns single face")
    void detectFaces_returnsSingleFace() {
        FaceDetectionResult result = adapter.detectFaces(new byte[100]);

        assertThat(result.facesDetected()).isEqualTo(1);
        assertThat(result.details()).isNotBlank();
    }
}

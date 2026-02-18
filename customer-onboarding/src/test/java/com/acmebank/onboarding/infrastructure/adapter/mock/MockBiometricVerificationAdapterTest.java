package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.application.port.out.BiometricVerification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("MockBiometricVerificationAdapter")
class MockBiometricVerificationAdapterTest {

  private MockBiometricVerificationAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new MockBiometricVerificationAdapter();
  }

  @Nested
  @DisplayName("verifyFaceMatch()")
  class VerifyFaceMatchTests {

    @Test
    @DisplayName("returns successful match with 95% confidence")
    void verifyFaceMatch_normalInput_returnsSuccessfulMatch() {
      BiometricVerification.VerificationResult result =
          adapter.verifyFaceMatch("selfie".getBytes(), "idPhoto".getBytes());

      assertThat(result.matched()).isTrue();
      assertThat(result.confidence()).isEqualTo(0.95);
      assertThat(result.reason()).contains("Mock");
    }

    @Test
    @DisplayName("handles null selfie gracefully")
    void verifyFaceMatch_nullSelfie_returnsSuccessfulMatch() {
      BiometricVerification.VerificationResult result =
          adapter.verifyFaceMatch(null, "idPhoto".getBytes());

      assertThat(result.matched()).isTrue();
      assertThat(result.confidence()).isEqualTo(0.95);
    }

    @Test
    @DisplayName("handles null idPhoto gracefully")
    void verifyFaceMatch_nullIdPhoto_returnsSuccessfulMatch() {
      BiometricVerification.VerificationResult result =
          adapter.verifyFaceMatch("selfie".getBytes(), null);

      assertThat(result.matched()).isTrue();
    }

    @Test
    @DisplayName("handles both null inputs gracefully")
    void verifyFaceMatch_bothNull_returnsSuccessfulMatch() {
      BiometricVerification.VerificationResult result = adapter.verifyFaceMatch(null, null);

      assertThat(result.matched()).isTrue();
    }
  }

  @Nested
  @DisplayName("detectLiveness()")
  class DetectLivenessTests {

    @Test
    @DisplayName("returns live with 95% confidence")
    void detectLiveness_normalInput_returnsLive() {
      BiometricVerification.LivenessResult result =
          adapter.detectLiveness("selfie".getBytes());

      assertThat(result.isLive()).isTrue();
      assertThat(result.confidence()).isEqualTo(0.95);
    }

    @Test
    @DisplayName("handles null selfie gracefully")
    void detectLiveness_nullSelfie_returnsLive() {
      BiometricVerification.LivenessResult result = adapter.detectLiveness(null);

      assertThat(result.isLive()).isTrue();
      assertThat(result.confidence()).isEqualTo(0.95);
    }
  }

  @Nested
  @DisplayName("detectFaces()")
  class DetectFacesTests {

    @Test
    @DisplayName("returns single face detected")
    void detectFaces_normalInput_returnsSingleFace() {
      BiometricVerification.FaceDetectionResult result =
          adapter.detectFaces("image".getBytes());

      assertThat(result.facesDetected()).isEqualTo(1);
      assertThat(result.details()).contains("Mock");
    }

    @Test
    @DisplayName("handles null image gracefully")
    void detectFaces_nullImage_returnsSingleFace() {
      BiometricVerification.FaceDetectionResult result = adapter.detectFaces(null);

      assertThat(result.facesDetected()).isEqualTo(1);
    }
  }
}

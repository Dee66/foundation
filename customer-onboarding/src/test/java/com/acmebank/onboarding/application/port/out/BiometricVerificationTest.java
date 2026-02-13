package com.acmebank.onboarding.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("BiometricVerification")
class BiometricVerificationTest {

  @Nested
  @DisplayName("VerificationResult")
  class VerificationResultTest {

    @Test
    @DisplayName("accepts confidence at lower bound (0.0)")
    void construction_confidenceZero_succeeds() {
      var result = new BiometricVerification.VerificationResult(false, 0.0, "No match");
      assertThat(result.confidence()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("accepts confidence at upper bound (1.0)")
    void construction_confidenceOne_succeeds() {
      var result = new BiometricVerification.VerificationResult(true, 1.0, "Perfect match");
      assertThat(result.confidence()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("rejects negative confidence")
    void construction_negativeConfidence_throwsIAE() {
      assertThatThrownBy(() -> new BiometricVerification.VerificationResult(false, -0.1, "Bad"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("confidence");
    }

    @Test
    @DisplayName("rejects confidence above 1.0")
    void construction_confidenceAboveOne_throwsIAE() {
      assertThatThrownBy(() -> new BiometricVerification.VerificationResult(true, 1.1, "Over"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("confidence");
    }
  }

  @Nested
  @DisplayName("LivenessResult")
  class LivenessResultTest {

    @Test
    @DisplayName("rejects negative confidence")
    void construction_negativeConfidence_throwsIAE() {
      assertThatThrownBy(() -> new BiometricVerification.LivenessResult(true, -0.01))
          .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("rejects confidence above 1.0")
    void construction_confidenceAboveOne_throwsIAE() {
      assertThatThrownBy(() -> new BiometricVerification.LivenessResult(true, 1.01))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Nested
  @DisplayName("FaceDetectionResult")
  class FaceDetectionResultTest {

    @Test
    @DisplayName("rejects negative face count")
    void construction_negativeFacesDetected_throwsIAE() {
      assertThatThrownBy(() -> new BiometricVerification.FaceDetectionResult(-1, "Invalid"))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }
}

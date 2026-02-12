package com.acmebank.onboarding.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("BiometricVerification")
class BiometricVerificationTest {

  @Nested
  @DisplayName("VerificationResult")
  class VerificationResultTest {

    @Test
    @DisplayName("construction_matched_preservesAllFields")
    void construction_matched_preservesAllFields() {
      var result =
          new BiometricVerification.VerificationResult(true, 0.98, "High confidence match");

      assertThat(result.matched()).isTrue();
      assertThat(result.confidence()).isEqualTo(0.98);
      assertThat(result.reason()).isEqualTo("High confidence match");
    }

    @Test
    @DisplayName("construction_notMatched_preservesAllFields")
    void construction_notMatched_preservesAllFields() {
      var result = new BiometricVerification.VerificationResult(false, 0.12, "No match found");

      assertThat(result.matched()).isFalse();
      assertThat(result.confidence()).isEqualTo(0.12);
      assertThat(result.reason()).isEqualTo("No match found");
    }

    @Test
    @DisplayName("equality_sameFields_areEqual")
    void equality_sameFields_areEqual() {
      var a = new BiometricVerification.VerificationResult(true, 0.95, "Match");
      var b = new BiometricVerification.VerificationResult(true, 0.95, "Match");

      assertThat(a).isEqualTo(b);
      assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("equality_differentFields_areNotEqual")
    void equality_differentFields_areNotEqual() {
      var a = new BiometricVerification.VerificationResult(true, 0.95, "Match");
      var b = new BiometricVerification.VerificationResult(false, 0.50, "No match");

      assertThat(a).isNotEqualTo(b);
    }
  }

  @Nested
  @DisplayName("LivenessResult")
  class LivenessResultTest {

    @Test
    @DisplayName("construction_live_preservesAllFields")
    void construction_live_preservesAllFields() {
      var result = new BiometricVerification.LivenessResult(true, 0.99);

      assertThat(result.isLive()).isTrue();
      assertThat(result.confidence()).isEqualTo(0.99);
    }

    @Test
    @DisplayName("construction_notLive_preservesAllFields")
    void construction_notLive_preservesAllFields() {
      var result = new BiometricVerification.LivenessResult(false, 0.15);

      assertThat(result.isLive()).isFalse();
      assertThat(result.confidence()).isEqualTo(0.15);
    }

    @Test
    @DisplayName("equality_sameFields_areEqual")
    void equality_sameFields_areEqual() {
      var a = new BiometricVerification.LivenessResult(true, 0.99);
      var b = new BiometricVerification.LivenessResult(true, 0.99);

      assertThat(a).isEqualTo(b);
      assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("equality_differentFields_areNotEqual")
    void equality_differentFields_areNotEqual() {
      var a = new BiometricVerification.LivenessResult(true, 0.99);
      var b = new BiometricVerification.LivenessResult(false, 0.10);

      assertThat(a).isNotEqualTo(b);
    }
  }

  @Nested
  @DisplayName("FaceDetectionResult")
  class FaceDetectionResultTest {

    @Test
    @DisplayName("construction_facesDetected_preservesAllFields")
    void construction_facesDetected_preservesAllFields() {
      var result = new BiometricVerification.FaceDetectionResult(2, "Two faces in frame");

      assertThat(result.facesDetected()).isEqualTo(2);
      assertThat(result.details()).isEqualTo("Two faces in frame");
    }

    @Test
    @DisplayName("construction_noFaces_preservesAllFields")
    void construction_noFaces_preservesAllFields() {
      var result = new BiometricVerification.FaceDetectionResult(0, "No faces detected");

      assertThat(result.facesDetected()).isZero();
      assertThat(result.details()).isEqualTo("No faces detected");
    }

    @Test
    @DisplayName("equality_sameFields_areEqual")
    void equality_sameFields_areEqual() {
      var a = new BiometricVerification.FaceDetectionResult(1, "Single face");
      var b = new BiometricVerification.FaceDetectionResult(1, "Single face");

      assertThat(a).isEqualTo(b);
      assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("equality_differentFields_areNotEqual")
    void equality_differentFields_areNotEqual() {
      var a = new BiometricVerification.FaceDetectionResult(1, "Single face");
      var b = new BiometricVerification.FaceDetectionResult(3, "Multiple faces");

      assertThat(a).isNotEqualTo(b);
    }
  }
}

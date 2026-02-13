package com.acmebank.onboarding.application.port.out;

/**
 * Outbound port for facial biometric verification (e.g. AWS Rekognition).
 *
 * <p>Supports face matching between a selfie and an ID photo, liveness detection to prevent
 * spoofing, and face detection for image pre-validation. Implementations must be thread-safe.
 */
public interface BiometricVerification {

  /**
   * Compares a selfie against an ID document photo to verify identity.
   *
   * @param selfie the customer's live selfie image bytes
   * @param idPhoto the photo extracted from the customer's ID document
   * @return the match result with confidence score
   */
  VerificationResult verifyFaceMatch(byte[] selfie, byte[] idPhoto);

  /**
   * Determines whether the selfie is from a live person (not a photo of a photo).
   *
   * @param selfie the customer's live selfie image bytes
   * @return the liveness result with confidence score
   */
  LivenessResult detectLiveness(byte[] selfie);

  /**
   * Detects the number of faces present in an image.
   *
   * @param image the image bytes to analyse
   * @return the detection result including face count
   */
  FaceDetectionResult detectFaces(byte[] image);

  /**
   * Result of a face-match verification.
   *
   * @param matched whether the faces matched above the confidence threshold
   * @param confidence similarity score between 0.0 and 1.0
   * @param reason human-readable explanation of the result
   */
  record VerificationResult(boolean matched, double confidence, String reason) {
    public VerificationResult {
      if (confidence < 0.0 || confidence > 1.0) {
        throw new IllegalArgumentException("confidence must be between 0.0 and 1.0");
      }
    }
  }

  /**
   * Result of a liveness detection check.
   *
   * @param isLive whether the selfie is from a live person
   * @param confidence liveness confidence score between 0.0 and 1.0
   */
  record LivenessResult(boolean isLive, double confidence) {
    public LivenessResult {
      if (confidence < 0.0 || confidence > 1.0) {
        throw new IllegalArgumentException("confidence must be between 0.0 and 1.0");
      }
    }
  }

  /**
   * Result of face detection in an image.
   *
   * @param facesDetected number of faces found
   * @param details human-readable detection details
   */
  record FaceDetectionResult(int facesDetected, String details) {
    public FaceDetectionResult {
      if (facesDetected < 0) {
        throw new IllegalArgumentException("facesDetected must not be negative");
      }
    }
  }
}

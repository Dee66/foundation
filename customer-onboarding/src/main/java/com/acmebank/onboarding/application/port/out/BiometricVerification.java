package com.acmebank.onboarding.application.port.out;

public interface BiometricVerification {
    VerificationResult verifyFaceMatch(byte[] selfie, byte[] idPhoto);
    LivenessResult detectLiveness(byte[] selfie);
    FaceDetectionResult detectFaces(byte[] image);

    record VerificationResult(boolean matched, double confidence, String reason) {}
    record LivenessResult(boolean isLive, double confidence) {}
    record FaceDetectionResult(int facesDetected, String details) {}
}

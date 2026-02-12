package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.BiometricVerification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Mock implementation of {@link BiometricVerification} for local development.
 *
 * <p>Returns configurable, deterministic results without calling AWS Rekognition.
 * Activated only under the {@code dev} profile. Logs every invocation so
 * developers can see the flow in console output.</p>
 */
@Component
@Profile("dev")
public class MockBiometricVerificationAdapter implements BiometricVerification {

    private static final Logger log = LoggerFactory.getLogger(MockBiometricVerificationAdapter.class);

    private static final double DEFAULT_CONFIDENCE = 0.95;

    @Override
    public VerificationResult verifyFaceMatch(final byte[] selfie, final byte[] idPhoto) {
        log.info("MOCK: verifyFaceMatch called — selfie={} bytes, idPhoto={} bytes",
                selfie != null ? selfie.length : 0,
                idPhoto != null ? idPhoto.length : 0);
        return new VerificationResult(true, DEFAULT_CONFIDENCE, "Mock face match — always succeeds");
    }

    @Override
    public LivenessResult detectLiveness(final byte[] selfie) {
        log.info("MOCK: detectLiveness called — selfie={} bytes",
                selfie != null ? selfie.length : 0);
        return new LivenessResult(true, DEFAULT_CONFIDENCE);
    }

    @Override
    public FaceDetectionResult detectFaces(final byte[] image) {
        log.info("MOCK: detectFaces called — image={} bytes",
                image != null ? image.length : 0);
        return new FaceDetectionResult(1, "Mock — single face detected");
    }
}

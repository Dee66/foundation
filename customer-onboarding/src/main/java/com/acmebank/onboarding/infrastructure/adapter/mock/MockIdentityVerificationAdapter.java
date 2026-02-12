package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.IdentityVerification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Mock implementation of {@link IdentityVerification} for local development.
 *
 * <p>Simulates DHA identity verification without calling the external API.
 * Returns deterministic results based on simple heuristics:</p>
 * <ul>
 *   <li>ID numbers ending in "0000": {@code NOT_FOUND}</li>
 *   <li>ID numbers ending in "9999": {@code DECEASED}</li>
 *   <li>All others: {@code VERIFIED}</li>
 * </ul>
 *
 * <p>This allows developers to test different verification outcomes locally
 * by varying the ID number suffix.</p>
 */
@Component
@Profile("dev")
public class MockIdentityVerificationAdapter implements IdentityVerification {

    private static final Logger log = LoggerFactory.getLogger(MockIdentityVerificationAdapter.class);

    @Override
    public VerificationResult verifyIdentity(final String idNumber) {
        log.info("MOCK: verifyIdentity — idNumber={}...{}", maskedPrefix(idNumber), lastFour(idNumber));

        if (idNumber != null && idNumber.endsWith("0000")) {
            return new VerificationResult(false, VerificationStatus.NOT_FOUND, "MOCK-NF-" + idNumber);
        }
        if (idNumber != null && idNumber.endsWith("9999")) {
            return new VerificationResult(false, VerificationStatus.DECEASED, "MOCK-DC-" + idNumber);
        }

        return new VerificationResult(true, VerificationStatus.VERIFIED, "MOCK-OK-" + idNumber);
    }

    @Override
    public HealthStatus checkProviderHealth() {
        log.debug("MOCK: checkProviderHealth — always available");
        return new HealthStatus(true, "DHA-MOCK", Instant.now());
    }

    private String maskedPrefix(final String idNumber) {
        if (idNumber == null || idNumber.length() < 5) {
            return "***";
        }
        return "*".repeat(idNumber.length() - 4);
    }

    private String lastFour(final String idNumber) {
        if (idNumber == null || idNumber.length() < 4) {
            return idNumber;
        }
        return idNumber.substring(idNumber.length() - 4);
    }
}

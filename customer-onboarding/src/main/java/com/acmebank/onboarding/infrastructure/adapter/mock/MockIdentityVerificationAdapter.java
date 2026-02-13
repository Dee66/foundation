package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.IdentityVerification;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Mock implementation of {@link IdentityVerification} for local development.
 *
 * <p>Simulates DHA identity verification without calling the external API. Returns deterministic
 * results based on ID number suffix, allowing developers to test every verification outcome:
 *
 * <ul>
 *   <li>Ending in "0000": {@code NOT_FOUND}
 *   <li>Ending in "9999": {@code DECEASED}
 *   <li>Ending in "8888": {@code PROVIDER_UNAVAILABLE}
 *   <li>Ending in "7777": {@code TIMEOUT}
 *   <li>Ending in "6666": {@code ERROR}
 *   <li>All others: {@code VERIFIED}
 * </ul>
 */
@Component
@Profile("dev")
public class MockIdentityVerificationAdapter implements IdentityVerification {

  private static final Logger log = LoggerFactory.getLogger(MockIdentityVerificationAdapter.class);

  @Override
  public VerificationResult verifyIdentity(final String idNumber) {
    log.info("MOCK: verifyIdentity - idNumber={}...{}", maskedPrefix(idNumber), lastFour(idNumber));

    if (idNumber == null) {
      return new VerificationResult(
          false, VerificationStatus.ERROR, "MOCK-ERR-null");
    }

    if (idNumber.endsWith("0000")) {
      return new VerificationResult(
          false, VerificationStatus.NOT_FOUND, "MOCK-NF-" + lastFour(idNumber));
    }
    if (idNumber.endsWith("9999")) {
      return new VerificationResult(
          false, VerificationStatus.DECEASED, "MOCK-DC-" + lastFour(idNumber));
    }
    if (idNumber.endsWith("8888")) {
      return new VerificationResult(
          false, VerificationStatus.PROVIDER_UNAVAILABLE, "MOCK-PU-" + lastFour(idNumber));
    }
    if (idNumber.endsWith("7777")) {
      return new VerificationResult(
          false, VerificationStatus.TIMEOUT, "MOCK-TO-" + lastFour(idNumber));
    }
    if (idNumber.endsWith("6666")) {
      return new VerificationResult(
          false, VerificationStatus.ERROR, "MOCK-ERR-" + lastFour(idNumber));
    }

    return new VerificationResult(
        true, VerificationStatus.VERIFIED, "MOCK-OK-" + lastFour(idNumber));
  }

  @Override
  public HealthStatus checkProviderHealth() {
    log.debug("MOCK: checkProviderHealth - always available");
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

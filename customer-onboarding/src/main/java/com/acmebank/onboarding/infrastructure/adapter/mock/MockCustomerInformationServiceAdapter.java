package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.CustomerInformationService;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Mock implementation of {@link CustomerInformationService} for local development.
 *
 * <p>Simulates CIF lookups without connecting to the core banking system. Returns deterministic
 * results:
 *
 * <ul>
 *   <li>ID numbers ending in "1111": existing customer with CIF number
 *   <li>All others: not found (new customer)
 * </ul>
 */
@Component
@Profile("dev")
public class MockCustomerInformationServiceAdapter implements CustomerInformationService {

  private static final Logger log =
      LoggerFactory.getLogger(MockCustomerInformationServiceAdapter.class);

  @Override
  public Optional<CustomerReference> findByIdNumber(final String idNumber) {
    log.info(
        "MOCK: findByIdNumber - checking CIF for ID ending in ...{}",
        idNumber != null && idNumber.length() >= 4
            ? idNumber.substring(idNumber.length() - 4)
            : idNumber);

    if (idNumber != null && idNumber.endsWith("1111")) {
      String prefix = idNumber.length() >= 6 ? idNumber.substring(0, 6) : idNumber;
      return Optional.of(new CustomerReference("CIF-MOCK-" + prefix, true));
    }
    return Optional.empty();
  }

  @Override
  public HealthStatus checkHealth() {
    log.debug("MOCK: checkHealth - CIF always available");
    return new HealthStatus(true, Instant.now());
  }
}

package com.acmebank.onboarding.application.port.out;

import java.time.Instant;
import java.util.Optional;

/**
 * Port for querying the Customer Information File (CIF) — the master customer record system. Used
 * during onboarding to check for existing customers and retrieve reference data. Read-only for now;
 * write operations deferred until the domain model is defined.
 */
public interface CustomerInformationService {

  /**
   * Checks whether a customer record already exists in the CIF.
   *
   * @param idNumber the South African ID number (13 digits)
   * @return the existing customer reference, or empty if not found
   */
  Optional<CustomerReference> findByIdNumber(String idNumber);

  /**
   * Checks the availability of the CIF system.
   *
   * @return the health status
   */
  HealthStatus checkHealth();

  /**
   * Reference to an existing CIF customer record.
   *
   * <p>Intentionally minimal. Full customer data retrieval requires domain model decisions
   * (POST-REQ).
   *
   * @param cifNumber the unique CIF identifier
   * @param existingCustomer whether the customer has active products
   */
  record CustomerReference(String cifNumber, boolean existingCustomer) {}

  /**
   * Health status of the CIF system.
   *
   * @param available whether the CIF system is currently accepting requests
   * @param lastChecked when the health was last assessed
   */
  record HealthStatus(boolean available, Instant lastChecked) {}
}

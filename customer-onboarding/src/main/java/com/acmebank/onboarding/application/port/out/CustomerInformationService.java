package com.acmebank.onboarding.application.port.out;

import java.time.Instant;
import java.util.Optional;

/**
 * Port for interacting with the Customer Information File (CIF) — the core banking
 * master customer record system.
 *
 * <p>The CIF is the single source of truth for customer identity, accounts, products,
 * and relationships across all business units. During onboarding, this port is used to:</p>
 * <ul>
 *   <li>Check whether a customer record already exists (prevent duplicates)</li>
 *   <li>Retrieve basic customer reference data for cross-referencing</li>
 * </ul>
 *
 * <p><strong>Implementation considerations:</strong></p>
 * <ul>
 *   <li>Internal API — expected to be more reliable than external providers (DHA)</li>
 *   <li>Multiple business units may consume the same CIF (business banking, personal banking)</li>
 *   <li>Read operations should be idempotent and safe to retry</li>
 *   <li>Write operations (creating/updating CIF records) deferred until domain model is defined</li>
 * </ul>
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
     * <p>Intentionally minimal — full customer data retrieval requires
     * domain model decisions (POST-REQ).</p>
     *
     * @param cifNumber        the unique CIF identifier
     * @param existingCustomer whether the customer has active products
     */
    record CustomerReference(
            String cifNumber,
            boolean existingCustomer
    ) {}

    /**
     * Health status of the CIF system.
     *
     * @param available   whether the CIF system is currently accepting requests
     * @param lastChecked when the health was last assessed
     */
    record HealthStatus(
            boolean available,
            Instant lastChecked
    ) {}
}

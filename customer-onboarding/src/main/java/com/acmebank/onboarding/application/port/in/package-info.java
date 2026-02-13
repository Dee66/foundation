/**
 * Inbound ports: use-case interfaces that the application layer exposes to driving adapters.
 *
 * <p>Each interface in this package defines a single application use case. Driving adapters (REST
 * controllers, message listeners, scheduled tasks) depend on these interfaces — never on
 * implementation classes — to invoke business logic.
 *
 * <p>Implementations live in {@code com.acmebank.onboarding.application.service} and are injected
 * via constructor injection.
 *
 * <p><strong>Note:</strong> This package is empty until Day 1 requirements define the domain model
 * and use cases. See ADR-003 for the domain model approach decision.
 */
package com.acmebank.onboarding.application.port.in;

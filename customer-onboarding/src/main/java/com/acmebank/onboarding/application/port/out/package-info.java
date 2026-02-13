/**
 * Outbound port interfaces for the hexagonal architecture.
 *
 * <p>These interfaces define the contracts for external services (biometrics, document storage,
 * identity verification, notifications, virus scanning, secrets management, and idempotency).
 * Production adapters live in {@code infrastructure.adapter} and {@code infrastructure.security};
 * mock adapters for local development live in {@code infrastructure.adapter.mock}.
 */
package com.acmebank.onboarding.application.port.out;

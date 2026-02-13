/**
 * Mock adapters for local development and testing.
 *
 * <p>Each adapter implements an outbound port using in-memory data structures, avoiding external
 * service dependencies. Activated only under the {@code dev} profile. All stateful mocks expose
 * package-private {@code size()} and {@code clear()} methods for test isolation.
 */
package com.acmebank.onboarding.infrastructure.adapter.mock;

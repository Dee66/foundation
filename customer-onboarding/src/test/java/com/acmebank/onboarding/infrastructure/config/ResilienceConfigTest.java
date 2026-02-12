package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.registry.RegistryEventConsumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link ResilienceConfig}.
 */
@DisplayName("ResilienceConfig")
class ResilienceConfigTest {

    private ResilienceConfig config;

    @BeforeEach
    void setUp() {
        config = new ResilienceConfig();
    }

    @Test
    @DisplayName("circuitBreakerEventConsumer produces non-null consumer")
    void circuitBreakerEventConsumer_returnsNonNull() {
        RegistryEventConsumer<CircuitBreaker> consumer = config.circuitBreakerEventConsumer();
        assertThat(consumer).isNotNull();
    }

    @Test
    @DisplayName("consumer is invoked when circuit breaker is registered via registry")
    void circuitBreakerEventConsumer_invokedOnRegistration() {
        RegistryEventConsumer<CircuitBreaker> consumer = config.circuitBreakerEventConsumer();

        // Build a registry that uses our consumer — the registry fires EntryAddedEvent internally
        CircuitBreakerRegistry registry = CircuitBreakerRegistry.custom()
                .withCircuitBreakerConfig(CircuitBreakerConfig.custom()
                        .slidingWindowSize(5)
                        .failureRateThreshold(50)
                        .build())
                .addRegistryEventConsumer(consumer)
                .build();

        assertThatCode(() -> registry.circuitBreaker("test-breaker"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("consumer logs state transitions without error")
    void circuitBreakerEventConsumer_stateTransitions_noError() {
        RegistryEventConsumer<CircuitBreaker> consumer = config.circuitBreakerEventConsumer();

        CircuitBreakerRegistry registry = CircuitBreakerRegistry.custom()
                .withCircuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
                .addRegistryEventConsumer(consumer)
                .build();

        CircuitBreaker breaker = registry.circuitBreaker("transition-test");

        // Force state transitions — our consumer should log them
        assertThatCode(() -> {
            breaker.transitionToOpenState();
            breaker.transitionToHalfOpenState();
            breaker.transitionToClosedState();
        }).doesNotThrowAnyException();

        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    @DisplayName("consumer handles multiple circuit breaker registrations")
    void circuitBreakerEventConsumer_multipleBreakers() {
        RegistryEventConsumer<CircuitBreaker> consumer = config.circuitBreakerEventConsumer();

        CircuitBreakerRegistry registry = CircuitBreakerRegistry.custom()
                .withCircuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
                .addRegistryEventConsumer(consumer)
                .build();

        assertThatCode(() -> {
            registry.circuitBreaker("breaker-one");
            registry.circuitBreaker("breaker-two");
            registry.circuitBreaker("breaker-three");
        }).doesNotThrowAnyException();

        assertThat(registry.getAllCircuitBreakers()).hasSize(3);
    }
}

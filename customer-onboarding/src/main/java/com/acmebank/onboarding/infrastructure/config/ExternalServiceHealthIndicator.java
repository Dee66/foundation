package com.acmebank.onboarding.infrastructure.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

/**
 * Generic health indicator that reports circuit breaker state for an external service.
 *
 * <p>Maps circuit breaker states to health statuses:
 * <ul>
 *   <li>CLOSED → UP (service is healthy)</li>
 *   <li>HALF_OPEN → UP with warning details</li>
 *   <li>OPEN → DOWN (service is unreachable)</li>
 * </ul>
 *
 * <p>Usage: Register one per external service in a config class:</p>
 * <pre>{@code
 * @Bean
 * public HealthIndicator dhaHealthIndicator(CircuitBreakerRegistry registry) {
 *     return new ExternalServiceHealthIndicator(registry, "dha-identity");
 * }
 * }</pre>
 */
public class ExternalServiceHealthIndicator implements HealthIndicator {

    private final CircuitBreakerRegistry registry;
    private final String circuitBreakerName;

    /**
     * Creates a health indicator for a named circuit breaker.
     *
     * @param registry           the circuit breaker registry
     * @param circuitBreakerName name of the circuit breaker to monitor
     */
    public ExternalServiceHealthIndicator(CircuitBreakerRegistry registry,
                                           String circuitBreakerName) {
        if (registry == null) {
            throw new IllegalArgumentException("registry must not be null");
        }
        if (circuitBreakerName == null || circuitBreakerName.isBlank()) {
            throw new IllegalArgumentException("circuitBreakerName must not be blank");
        }
        this.registry = registry;
        this.circuitBreakerName = circuitBreakerName;
    }

    @Override
    public Health health() {
        CircuitBreaker cb = registry.find(circuitBreakerName).orElse(null);

        if (cb == null) {
            return Health.unknown()
                    .withDetail("circuitBreaker", circuitBreakerName)
                    .withDetail("reason", "Circuit breaker not registered")
                    .build();
        }

        CircuitBreaker.State state = cb.getState();
        CircuitBreaker.Metrics metrics = cb.getMetrics();

        return switch (state) {
            case CLOSED -> Health.up()
                    .withDetail("circuitBreaker", circuitBreakerName)
                    .withDetail("state", "CLOSED")
                    .withDetail("failureRate", metrics.getFailureRate())
                    .withDetail("bufferedCalls", metrics.getNumberOfBufferedCalls())
                    .build();

            case HALF_OPEN -> Health.up()
                    .withDetail("circuitBreaker", circuitBreakerName)
                    .withDetail("state", "HALF_OPEN")
                    .withDetail("failureRate", metrics.getFailureRate())
                    .withDetail("warning", "Service recovering — permitting test calls")
                    .build();

            case OPEN -> Health.down()
                    .withDetail("circuitBreaker", circuitBreakerName)
                    .withDetail("state", "OPEN")
                    .withDetail("failureRate", metrics.getFailureRate())
                    .withDetail("notPermittedCalls", metrics.getNumberOfNotPermittedCalls())
                    .build();

            default -> Health.unknown()
                    .withDetail("circuitBreaker", circuitBreakerName)
                    .withDetail("state", state.name())
                    .build();
        };
    }
}

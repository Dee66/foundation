package com.acmebank.onboarding.infrastructure.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

/**
 * Health indicator that maps a named circuit breaker's state to Spring Boot health status (CLOSED →
 * UP, HALF_OPEN → UP with warning, OPEN → DOWN). Register one per external service.
 */
public class ExternalServiceHealthIndicator implements HealthIndicator {

  private final CircuitBreakerRegistry registry;
  private final String circuitBreakerName;

  /**
   * Creates a health indicator for a named circuit breaker.
   *
   * @param registry the circuit breaker registry
   * @param circuitBreakerName name of the circuit breaker to monitor
   */
  public ExternalServiceHealthIndicator(
      CircuitBreakerRegistry registry, String circuitBreakerName) {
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
      case CLOSED ->
          Health.up()
              .withDetail("circuitBreaker", circuitBreakerName)
              .withDetail("state", "CLOSED")
              .withDetail("failureRate", metrics.getFailureRate())
              .withDetail("bufferedCalls", metrics.getNumberOfBufferedCalls())
              .build();

      case HALF_OPEN ->
          Health.up()
              .withDetail("circuitBreaker", circuitBreakerName)
              .withDetail("state", "HALF_OPEN")
              .withDetail("failureRate", metrics.getFailureRate())
              .withDetail("warning", "Service recovering - permitting test calls")
              .build();

      case OPEN ->
          Health.down()
              .withDetail("circuitBreaker", circuitBreakerName)
              .withDetail("state", "OPEN")
              .withDetail("failureRate", metrics.getFailureRate())
              .withDetail("notPermittedCalls", metrics.getNumberOfNotPermittedCalls())
              .build();

      default ->
          Health.unknown()
              .withDetail("circuitBreaker", circuitBreakerName)
              .withDetail("state", state.name())
              .build();
    };
  }
}

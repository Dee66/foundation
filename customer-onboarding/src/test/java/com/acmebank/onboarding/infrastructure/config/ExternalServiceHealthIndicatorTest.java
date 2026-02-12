package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

@DisplayName("ExternalServiceHealthIndicator")
class ExternalServiceHealthIndicatorTest {

    private CircuitBreakerRegistry registry;

    @BeforeEach
    void setUp() {
        registry = CircuitBreakerRegistry.ofDefaults();
    }

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("rejects null registry")
        void constructor_nullRegistry_throws() {
            assertThatThrownBy(() -> new ExternalServiceHealthIndicator(null, "test"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("rejects blank name")
        void constructor_blankName_throws() {
            assertThatThrownBy(() -> new ExternalServiceHealthIndicator(registry, ""))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("rejects null name")
        void constructor_nullName_throws() {
            assertThatThrownBy(() -> new ExternalServiceHealthIndicator(registry, null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("health()")
    class HealthTests {

        @Test
        @DisplayName("returns UP when circuit breaker is CLOSED")
        void health_closedCircuitBreaker_up() {
            registry.circuitBreaker("test-service");
            var indicator = new ExternalServiceHealthIndicator(registry, "test-service");

            Health health = indicator.health();

            assertThat(health.getStatus()).isEqualTo(Status.UP);
            assertThat(health.getDetails()).containsEntry("state", "CLOSED");
            assertThat(health.getDetails()).containsEntry("circuitBreaker", "test-service");
        }

        @Test
        @DisplayName("returns DOWN when circuit breaker is OPEN")
        void health_openCircuitBreaker_down() {
            CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                    .slidingWindowSize(2)
                    .minimumNumberOfCalls(2)
                    .failureRateThreshold(50)
                    .build();
            CircuitBreaker cb = registry.circuitBreaker("failing-service", config);

            // Force the circuit breaker to OPEN by recording failures
            cb.transitionToOpenState();

            var indicator = new ExternalServiceHealthIndicator(registry, "failing-service");
            Health health = indicator.health();

            assertThat(health.getStatus()).isEqualTo(Status.DOWN);
            assertThat(health.getDetails()).containsEntry("state", "OPEN");
        }

        @Test
        @DisplayName("returns UNKNOWN when circuit breaker not registered")
        void health_unknownCircuitBreaker_unknown() {
            var indicator = new ExternalServiceHealthIndicator(registry, "nonexistent");

            Health health = indicator.health();

            assertThat(health.getStatus()).isEqualTo(Status.UNKNOWN);
            assertThat(health.getDetails()).containsEntry("reason", "Circuit breaker not registered");
        }

        @Test
        @DisplayName("returns UP with warning when HALF_OPEN")
        void health_halfOpenCircuitBreaker_upWithWarning() {
            CircuitBreaker cb = registry.circuitBreaker("recovering-service");
            cb.transitionToOpenState();
            cb.transitionToHalfOpenState();

            var indicator = new ExternalServiceHealthIndicator(registry, "recovering-service");
            Health health = indicator.health();

            assertThat(health.getStatus()).isEqualTo(Status.UP);
            assertThat(health.getDetails()).containsEntry("state", "HALF_OPEN");
            assertThat(health.getDetails()).containsKey("warning");
        }
    }
}

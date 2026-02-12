package com.acmebank.onboarding.infrastructure.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Resilience4j observability configuration.
 *
 * <p>The circuit breaker, retry, and time limiter instances are auto-configured
 * from {@code application.yml} by the {@code resilience4j-spring-boot3} starter.
 * This class adds cross-cutting concerns:</p>
 * <ul>
 *   <li>Logs circuit breaker state transitions (CLOSED → OPEN → HALF_OPEN)</li>
 *   <li>Logs slow call and failure events for operational awareness</li>
 * </ul>
 *
 * <p>Named configs in YAML:
 * <ul>
 *   <li>{@code default} — general-purpose resilience for internal services</li>
 *   <li>{@code unreliable-provider} — tuned for DHA and other flaky external APIs</li>
 * </ul></p>
 */
@Configuration
public class ResilienceConfig {

    private static final Logger log = LoggerFactory.getLogger(ResilienceConfig.class);

    /**
     * Registers an event consumer that logs circuit breaker state transitions
     * for every circuit breaker instance created in the registry.
     *
     * @return the registry event consumer
     */
    @Bean
    RegistryEventConsumer<CircuitBreaker> circuitBreakerEventConsumer() {
        return new RegistryEventConsumer<>() {

            @Override
            public void onEntryAddedEvent(final EntryAddedEvent<CircuitBreaker> event) {
                CircuitBreaker breaker = event.getAddedEntry();
                log.info("Circuit breaker registered: name={}, config={}",
                        breaker.getName(),
                        breaker.getCircuitBreakerConfig().getSlidingWindowSize());

                breaker.getEventPublisher()
                        .onStateTransition(e -> log.warn(
                                "Circuit breaker state change: name={}, from={}, to={}",
                                e.getCircuitBreakerName(),
                                e.getStateTransition().getFromState(),
                                e.getStateTransition().getToState()))
                        .onSlowCallRateExceeded(e -> log.warn(
                                "Circuit breaker slow call rate exceeded: name={}, rate={}%",
                                e.getCircuitBreakerName(),
                                e.getSlowCallRate()))
                        .onFailureRateExceeded(e -> log.warn(
                                "Circuit breaker failure rate exceeded: name={}, rate={}%",
                                e.getCircuitBreakerName(),
                                e.getFailureRate()))
                        .onCallNotPermitted(e -> log.warn(
                                "Circuit breaker call rejected (OPEN): name={}",
                                e.getCircuitBreakerName()));
            }

            @Override
            public void onEntryRemovedEvent(
                    final io.github.resilience4j.core.registry.EntryRemovedEvent<CircuitBreaker> event) {
                log.info("Circuit breaker removed: name={}", event.getRemovedEntry().getName());
            }

            @Override
            public void onEntryReplacedEvent(
                    final io.github.resilience4j.core.registry.EntryReplacedEvent<CircuitBreaker> event) {
                log.info("Circuit breaker replaced: name={}", event.getNewEntry().getName());
            }
        };
    }
}

package com.acmebank.onboarding.infrastructure.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers health indicators for external service circuit breakers.
 *
 * <p>Each external integration gets its own health indicator that reports
 * circuit breaker state to the /actuator/health endpoint. This provides
 * Kubernetes readiness probe integration — if a critical service circuit
 * breaker is OPEN, the pod can be marked unready.</p>
 *
 * <p>Add new beans here as integrations are implemented.</p>
 */
@Configuration
public class HealthIndicatorConfig {

    /**
     * Health indicator for the DHA (Department of Home Affairs) identity
     * verification service.
     */
    @Bean
    public HealthIndicator dhaIdentityHealthIndicator(CircuitBreakerRegistry registry) {
        return new ExternalServiceHealthIndicator(registry, "dha-identity");
    }

    /**
     * Health indicator for the CIF (Customer Information File) service.
     */
    @Bean
    public HealthIndicator cifServiceHealthIndicator(CircuitBreakerRegistry registry) {
        return new ExternalServiceHealthIndicator(registry, "cif-service");
    }

    /**
     * Health indicator for the biometric verification (Rekognition) service.
     */
    @Bean
    public HealthIndicator biometricHealthIndicator(CircuitBreakerRegistry registry) {
        return new ExternalServiceHealthIndicator(registry, "biometric-verification");
    }
}

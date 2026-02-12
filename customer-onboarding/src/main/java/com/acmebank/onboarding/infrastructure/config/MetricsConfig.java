package com.acmebank.onboarding.infrastructure.config;

import io.micrometer.core.aop.TimedAspect;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Micrometer metrics configuration.
 *
 * <p>Configures metric instrumentation for the application:</p>
 * <ul>
 *   <li>{@code @Timed} annotation support via AOP for method-level timing</li>
 *   <li>Custom counters and timers registered during application startup</li>
 * </ul>
 *
 * <p>Metrics are exposed via the Prometheus actuator endpoint
 * ({@code /actuator/prometheus}) for scraping by monitoring infrastructure.</p>
 *
 * <p>Usage: annotate any Spring bean method with {@code @Timed("metric.name")}
 * to automatically record timing metrics.</p>
 */
@Configuration
public class MetricsConfig {

    /**
     * Enables the {@code @Timed} annotation for method-level metrics.
     *
     * <p>Without this bean, {@code @Timed} annotations are silently ignored.
     * The aspect intercepts method calls and records duration to Micrometer timers.</p>
     *
     * @param registry the Micrometer meter registry
     * @return timed aspect for AOP interception
     */
    @Bean
    public TimedAspect timedAspect(MeterRegistry registry) {
        return new TimedAspect(registry);
    }
}

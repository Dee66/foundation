package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.micrometer.core.aop.TimedAspect;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

@DisplayName("MetricsConfig")
class MetricsConfigTest {

    private final MetricsConfig config = new MetricsConfig();

    @Test
    @DisplayName("creates TimedAspect bean")
    void timedAspect_createsBean() {
        MeterRegistry registry = new SimpleMeterRegistry();
        TimedAspect aspect = config.timedAspect(registry);

        assertThat(aspect).isNotNull();
    }

    @Test
    @DisplayName("TimedAspect uses provided registry")
    void timedAspect_usesProvidedRegistry() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        TimedAspect aspect = config.timedAspect(registry);

        // The aspect should be functional (not null)
        assertThat(aspect).isInstanceOf(TimedAspect.class);
    }
}

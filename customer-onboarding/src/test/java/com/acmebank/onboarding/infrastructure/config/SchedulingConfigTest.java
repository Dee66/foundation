package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.EnableScheduling;

@DisplayName("SchedulingConfig")
class SchedulingConfigTest {

    @Test
    @DisplayName("is annotated with @EnableScheduling")
    void schedulingConfig_hasEnableSchedulingAnnotation() {
        assertThat(SchedulingConfig.class.isAnnotationPresent(EnableScheduling.class))
                .isTrue();
    }

    @Test
    @DisplayName("can be instantiated")
    void schedulingConfig_canBeInstantiated() {
        SchedulingConfig config = new SchedulingConfig();
        assertThat(config).isNotNull();
    }
}

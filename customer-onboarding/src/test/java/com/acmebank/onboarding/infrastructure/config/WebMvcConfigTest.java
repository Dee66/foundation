package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.api.ApiVersionRequestMappingHandler;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("WebMvcConfig")
class WebMvcConfigTest {

    private final WebMvcConfig config = new WebMvcConfig();

    @Test
    @DisplayName("getRequestMappingHandlerMapping returns ApiVersionRequestMappingHandler")
    void getRequestMappingHandlerMapping_returnsApiVersionMapping() {
        var result = config.getRequestMappingHandlerMapping();

        assertThat(result).isInstanceOf(ApiVersionRequestMappingHandler.class);
    }

    @Test
    @DisplayName("getRequestMappingHandlerMapping returns non-null instance")
    void getRequestMappingHandlerMapping_returnsNonNull() {
        assertThat(config.getRequestMappingHandlerMapping()).isNotNull();
    }
}

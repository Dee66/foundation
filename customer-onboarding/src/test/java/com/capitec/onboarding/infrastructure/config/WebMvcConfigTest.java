package com.capitec.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.capitec.onboarding.infrastructure.web.ApiVersionRequestMappingHandler;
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
}

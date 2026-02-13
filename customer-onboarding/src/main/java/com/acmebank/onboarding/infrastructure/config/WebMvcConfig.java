package com.acmebank.onboarding.infrastructure.config;

import com.acmebank.onboarding.infrastructure.web.ApiVersionRequestMappingHandler;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcRegistrations;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Registers the API versioning handler mapping with Spring MVC.
 *
 * <p>Replaces the default {@link RequestMappingHandlerMapping} with {@link
 * ApiVersionRequestMappingHandler}, which prepends {@code /api/v{version}} to controllers annotated
 * with {@link com.acmebank.onboarding.infrastructure.web.ApiVersion @ApiVersion}.
 */
@Configuration
public class WebMvcConfig implements WebMvcRegistrations {

  @Override
  public RequestMappingHandlerMapping getRequestMappingHandlerMapping() {
    return new ApiVersionRequestMappingHandler();
  }
}

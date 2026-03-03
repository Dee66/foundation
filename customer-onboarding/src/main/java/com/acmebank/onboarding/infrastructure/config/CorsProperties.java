package com.acmebank.onboarding.infrastructure.config;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * CORS configuration properties bound from the {@code cors.*} prefix.
 *
 * <p>Defaults to an empty list (deny all cross-origin requests). Each Spring profile must
 * explicitly configure allowed origins for its environment.
 *
 * @param allowedOrigins list of allowed origins; empty means no CORS allowed
 */
@Validated
@ConfigurationProperties(prefix = "cors")
public record CorsProperties(@NotNull @DefaultValue({}) List<String> allowedOrigins) {
  /**
   * Defensive copy; falls back to empty list if null (Spring's {@code @DefaultValue} handles this
   * in production).
   */
  public CorsProperties {
    allowedOrigins = allowedOrigins != null ? List.copyOf(allowedOrigins) : List.of();
  }
}

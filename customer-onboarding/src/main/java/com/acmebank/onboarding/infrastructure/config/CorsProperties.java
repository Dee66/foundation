package com.acmebank.onboarding.infrastructure.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * CORS configuration properties bound from the {@code cors.*} prefix.
 *
 * @param allowedOrigins list of allowed origins (defaults to localhost dev ports)
 */
@ConfigurationProperties(prefix = "cors")
public record CorsProperties(
    @DefaultValue({"http://localhost:3000", "http://localhost:4200", "http://localhost:5173"})
        List<String> allowedOrigins) {}

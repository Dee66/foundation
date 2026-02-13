package com.acmebank.onboarding.infrastructure.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Configuration properties for the outbound HTTP client.
 *
 * <p>Bound from {@code http.client.*} in application.yml.
 *
 * @param connectTimeoutMs TCP connection timeout in milliseconds (default 5000)
 * @param readTimeoutMs read/response timeout in milliseconds (default 10000)
 */
@Validated
@ConfigurationProperties(prefix = "http.client")
public record HttpClientProperties(
    @Positive @DefaultValue("5000") int connectTimeoutMs,
    @Positive @DefaultValue("10000") int readTimeoutMs) {}

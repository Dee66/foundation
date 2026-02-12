package com.acmebank.onboarding.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Positive;

/**
 * Configuration properties for the outbound HTTP client.
 *
 * <p>Bound from {@code http.client.*} in application.yml.</p>
 *
 * @param connectTimeoutMs TCP connection timeout in milliseconds
 * @param readTimeoutMs    read/response timeout in milliseconds
 */
@Validated
@ConfigurationProperties(prefix = "http.client")
public record HttpClientProperties(
        int connectTimeoutMs,
        int readTimeoutMs
) {
    /** Default connect timeout: 5 seconds. */
    private static final int DEFAULT_CONNECT_TIMEOUT = 5_000;
    /** Default read timeout: 10 seconds. */
    private static final int DEFAULT_READ_TIMEOUT = 10_000;

    /**
     * Canonical constructor with defaults for unset values.
     */
    public HttpClientProperties {
        if (connectTimeoutMs <= 0) {
            connectTimeoutMs = DEFAULT_CONNECT_TIMEOUT;
        }
        if (readTimeoutMs <= 0) {
            readTimeoutMs = DEFAULT_READ_TIMEOUT;
        }
    }
}

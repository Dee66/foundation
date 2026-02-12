package com.acmebank.onboarding.infrastructure.config;

import com.acmebank.onboarding.infrastructure.web.CorrelationIdFilter;

import org.slf4j.MDC;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Configures the outbound {@link RestClient} used for calling external services
 * (DHA, CIF, and any future integrations).
 *
 * <p>Features:</p>
 * <ul>
 *   <li>Connection and read timeouts from {@link HttpClientProperties}</li>
 *   <li>Automatic propagation of correlation IDs (X-Correlation-ID) from the
 *       inbound request MDC to outbound HTTP calls</li>
 *   <li>User-Agent header identifying this service</li>
 * </ul>
 *
 * <p>Adapters should inject {@code RestClient.Builder} and call {@code .build()}
 * to get a client pre-configured with timeouts and interceptors. Each adapter
 * can further customise the builder (e.g., set base URL) before building.</p>
 */
@Configuration
@EnableConfigurationProperties(HttpClientProperties.class)
public class HttpClientConfig {

    private static final String USER_AGENT = "acmebank-onboarding/0.1";

    /**
     * Provides a pre-configured {@link RestClient.Builder} that adapters inject
     * to create their own {@link RestClient} instances.
     *
     * @param properties timeout configuration
     * @return builder with timeouts and correlation ID interceptor
     */
    @Bean
    RestClient.Builder restClientBuilder(final HttpClientProperties properties) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeoutMs());
        factory.setReadTimeout(properties.readTimeoutMs());

        return RestClient.builder()
                .requestFactory(factory)
                .requestInterceptor(correlationIdInterceptor())
                .defaultHeader("User-Agent", USER_AGENT);
    }

    /**
     * Interceptor that copies the correlation ID from SLF4J MDC to the
     * outbound request's {@code X-Correlation-ID} header.
     *
     * <p>This ensures end-to-end traceability: inbound request → MDC →
     * outbound call → downstream service logs.</p>
     *
     * @return the interceptor
     */
    ClientHttpRequestInterceptor correlationIdInterceptor() {
        return (request, body, execution) -> {
            String correlationId = MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
            if (correlationId != null) {
                request.getHeaders().set(
                        CorrelationIdFilter.CORRELATION_ID_HEADER,
                        correlationId);
            }
            return execution.execute(request, body);
        };
    }
}

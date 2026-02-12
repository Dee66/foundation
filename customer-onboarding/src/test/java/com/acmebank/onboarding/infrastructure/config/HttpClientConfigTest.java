package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.infrastructure.web.CorrelationIdFilter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.web.client.RestClient;

/**
 * Tests for {@link HttpClientConfig}.
 */
@DisplayName("HttpClientConfig")
class HttpClientConfigTest {

    private HttpClientConfig config;

    @BeforeEach
    void setUp() {
        config = new HttpClientConfig();
    }

    @Nested
    @DisplayName("RestClient.Builder bean")
    class RestClientBuilderTests {

        @Test
        @DisplayName("produces a non-null builder")
        void restClientBuilder_returnsNonNull() {
            HttpClientProperties props = new HttpClientProperties(5000, 10000);
            RestClient.Builder builder = config.restClientBuilder(props);
            assertThat(builder).isNotNull();
        }

        @Test
        @DisplayName("builder can be used to build a RestClient")
        void restClientBuilder_canBuild() {
            HttpClientProperties props = new HttpClientProperties(5000, 10000);
            RestClient client = config.restClientBuilder(props).build();
            assertThat(client).isNotNull();
        }
    }

    @Nested
    @DisplayName("Correlation ID interceptor")
    class CorrelationIdInterceptorTests {

        private ClientHttpRequestInterceptor interceptor;

        @BeforeEach
        void setUp() {
            interceptor = config.correlationIdInterceptor();
        }

        @Test
        @DisplayName("propagates correlation ID from MDC to outbound header")
        void correlationIdInterceptor_propagatesFromMdc() throws Exception {
            String testCorrelationId = "test-correlation-123";
            MDC.put(CorrelationIdFilter.CORRELATION_ID_MDC_KEY, testCorrelationId);

            try {
                MockClientHttpRequest request = new MockClientHttpRequest(
                        HttpMethod.GET, java.net.URI.create("http://localhost:8080/test"));
                MockClientHttpResponse expectedResponse = new MockClientHttpResponse(
                        new byte[0], HttpStatus.OK);

                ClientHttpResponse response = interceptor.intercept(
                        request, new byte[0],
                        (req, body) -> expectedResponse);

                assertThat(request.getHeaders().getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER))
                        .isEqualTo(testCorrelationId);
                assertThat(response).isNotNull();
            } finally {
                MDC.remove(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
            }
        }

        @Test
        @DisplayName("does not set header when MDC has no correlation ID")
        void correlationIdInterceptor_noMdc_noHeader() throws Exception {
            MDC.remove(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);

            MockClientHttpRequest request = new MockClientHttpRequest(
                    HttpMethod.GET, java.net.URI.create("http://localhost:8080/test"));
            MockClientHttpResponse expectedResponse = new MockClientHttpResponse(
                    new byte[0], HttpStatus.OK);

            interceptor.intercept(request, new byte[0],
                    (req, body) -> expectedResponse);

            assertThat(request.getHeaders().get(CorrelationIdFilter.CORRELATION_ID_HEADER))
                    .isNull();
        }

        @Test
        @DisplayName("passes request through to execution chain")
        void correlationIdInterceptor_executesRequest() throws Exception {
            MDC.remove(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);

            MockClientHttpRequest request = new MockClientHttpRequest(
                    HttpMethod.POST, java.net.URI.create("http://localhost:8080/test"));
            MockClientHttpResponse expectedResponse = new MockClientHttpResponse(
                    "response-body".getBytes(), HttpStatus.CREATED);

            ClientHttpResponse response = interceptor.intercept(
                    request, new byte[0],
                    (req, body) -> expectedResponse);

            assertThat(response).isSameAs(expectedResponse);
        }
    }

    @Nested
    @DisplayName("HttpClientProperties")
    class HttpClientPropertiesTests {

        @Test
        @DisplayName("uses provided timeout values")
        void properties_usesProvidedValues() {
            HttpClientProperties props = new HttpClientProperties(3000, 8000);
            assertThat(props.connectTimeoutMs()).isEqualTo(3000);
            assertThat(props.readTimeoutMs()).isEqualTo(8000);
        }

        @Test
        @DisplayName("applies defaults for zero values")
        void properties_appliesDefaultsForZero() {
            HttpClientProperties props = new HttpClientProperties(0, 0);
            assertThat(props.connectTimeoutMs()).isEqualTo(5000);
            assertThat(props.readTimeoutMs()).isEqualTo(10000);
        }

        @Test
        @DisplayName("applies defaults for negative values")
        void properties_appliesDefaultsForNegative() {
            HttpClientProperties props = new HttpClientProperties(-1, -1);
            assertThat(props.connectTimeoutMs()).isEqualTo(5000);
            assertThat(props.readTimeoutMs()).isEqualTo(10000);
        }
    }
}

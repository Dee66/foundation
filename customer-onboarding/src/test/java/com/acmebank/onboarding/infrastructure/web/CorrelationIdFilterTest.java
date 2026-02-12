package com.acmebank.onboarding.infrastructure.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    private CorrelationIdFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new CorrelationIdFilter();
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
    }

    @Nested
    @DisplayName("Correlation ID extraction")
    class ExtractionTests {

        @Test
        @DisplayName("uses provided X-Correlation-ID header")
        void doFilter_withHeader_usesProvidedId() throws Exception {
            String expectedId = "abc-123-def-456";
            request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, expectedId);

            filter.doFilter(request, response, chain);

            assertThat(response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER))
                    .isEqualTo(expectedId);
        }

        @Test
        @DisplayName("generates UUID when header is absent")
        void doFilter_withoutHeader_generatesUuid() throws Exception {
            filter.doFilter(request, response, chain);

            String correlationId = response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
            assertThat(correlationId)
                    .isNotNull()
                    .isNotBlank()
                    .matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
        }

        @Test
        @DisplayName("generates UUID when header is blank")
        void doFilter_withBlankHeader_generatesUuid() throws Exception {
            request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, "   ");

            filter.doFilter(request, response, chain);

            String correlationId = response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
            assertThat(correlationId)
                    .isNotNull()
                    .doesNotContain("   ")
                    .matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
        }
    }

    @Nested
    @DisplayName("MDC management")
    class MdcTests {

        @Test
        @DisplayName("sets MDC correlationId during filter chain execution")
        void doFilter_setsMdcDuringChain() throws Exception {
            String expectedId = "test-correlation-id";
            request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, expectedId);

            MockFilterChain capturingChain = new MockFilterChain() {
                @Override
                public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                    assertThat(MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY))
                            .isEqualTo(expectedId);
                }
            };

            filter.doFilter(request, response, capturingChain);
        }

        @Test
        @DisplayName("cleans up MDC after filter completes")
        void doFilter_cleansMdcAfterCompletion() throws Exception {
            filter.doFilter(request, response, chain);

            assertThat(MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY))
                    .isNull();
        }

        @Test
        @DisplayName("cleans up MDC even when chain throws exception")
        void doFilter_cleansMdcOnException() throws Exception {
            MockFilterChain throwingChain = new MockFilterChain() {
                @Override
                public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
                        throws jakarta.servlet.ServletException {
                    throw new jakarta.servlet.ServletException("test exception");
                }
            };

            try {
                filter.doFilter(request, response, throwingChain);
            } catch (jakarta.servlet.ServletException ignored) {
                // Expected
            }

            assertThat(MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY))
                    .isNull();
        }
    }

    @Nested
    @DisplayName("Response header")
    class ResponseHeaderTests {

        @Test
        @DisplayName("adds correlation ID to response header")
        void doFilter_addsCorrelationIdToResponse() throws Exception {
            filter.doFilter(request, response, chain);

            assertThat(response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER))
                    .isNotNull();
        }

        @Test
        @DisplayName("generates unique IDs for different requests")
        void doFilter_generatesUniqueIds() throws Exception {
            MockHttpServletResponse response1 = new MockHttpServletResponse();
            MockHttpServletResponse response2 = new MockHttpServletResponse();

            filter.doFilter(new MockHttpServletRequest(), response1, new MockFilterChain());
            filter.doFilter(new MockHttpServletRequest(), response2, new MockFilterChain());

            String id1 = response1.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
            String id2 = response2.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);

            assertThat(id1).isNotEqualTo(id2);
        }
    }

    @Nested
    @DisplayName("Input validation")
    class InputValidationTests {

        @Test
        @DisplayName("accepts valid alphanumeric correlation ID")
        void doFilter_validAlphanumericId_acceptsIt() throws Exception {
            String customId = "my-custom-trace-id-12345";
            request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, customId);

            filter.doFilter(request, response, chain);

            assertThat(response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER))
                    .isEqualTo(customId);
        }

        @Test
        @DisplayName("rejects oversized header and generates UUID instead")
        void doFilter_oversizedHeader_generatesUuid() throws Exception {
            String longId = "x".repeat(10_000);
            request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, longId);

            filter.doFilter(request, response, chain);

            String correlationId = response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
            assertThat(correlationId)
                    .isNotEqualTo(longId)
                    .matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
        }

        @Test
        @DisplayName("rejects header with special characters and generates UUID instead")
        void doFilter_specialCharacters_generatesUuid() throws Exception {
            String malicious = "<script>alert('xss')</script>";
            request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, malicious);

            filter.doFilter(request, response, chain);

            String correlationId = response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
            assertThat(correlationId)
                    .isNotEqualTo(malicious)
                    .matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
        }

        @Test
        @DisplayName("accepts dots and underscores in correlation ID")
        void doFilter_dotsAndUnderscores_acceptsThem() throws Exception {
            String validId = "trace_id.sub-123";
            request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, validId);

            filter.doFilter(request, response, chain);

            assertThat(response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER))
                    .isEqualTo(validId);
        }

        @Test
        @DisplayName("empty string header generates new UUID")
        void doFilter_emptyStringHeader_generatesUuid() throws Exception {
            request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, "");

            filter.doFilter(request, response, chain);

            String correlationId = response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
            assertThat(correlationId).isNotNull().isNotEmpty();
        }
    }
}

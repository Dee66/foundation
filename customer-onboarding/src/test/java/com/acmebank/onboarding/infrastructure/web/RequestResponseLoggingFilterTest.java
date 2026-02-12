package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;

@DisplayName("RequestResponseLoggingFilter")
class RequestResponseLoggingFilterTest {

    private RequestResponseLoggingFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RequestResponseLoggingFilter();
    }

    @Nested
    @DisplayName("shouldNotFilter")
    class ShouldNotFilterTests {

        @Test
        @DisplayName("skips health endpoint")
        void shouldNotFilter_healthEndpoint_returnsTrue() {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
            assertThat(filter.shouldNotFilter(request)).isTrue();
        }

        @Test
        @DisplayName("skips prometheus endpoint")
        void shouldNotFilter_prometheusEndpoint_returnsTrue() {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/prometheus");
            assertThat(filter.shouldNotFilter(request)).isTrue();
        }

        @Test
        @DisplayName("skips metrics endpoint")
        void shouldNotFilter_metricsEndpoint_returnsTrue() {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/metrics");
            assertThat(filter.shouldNotFilter(request)).isTrue();
        }

        @Test
        @DisplayName("does not skip API endpoints")
        void shouldNotFilter_apiEndpoint_returnsFalse() {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/test");
            assertThat(filter.shouldNotFilter(request)).isFalse();
        }

        @Test
        @DisplayName("does not skip actuator info")
        void shouldNotFilter_actuatorInfo_returnsFalse() {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/info");
            assertThat(filter.shouldNotFilter(request)).isFalse();
        }
    }

    @Nested
    @DisplayName("extractBody")
    class ExtractBodyTests {

        @Test
        @DisplayName("returns [empty] for null content")
        void extractBody_nullContent_returnsEmpty() {
            assertThat(filter.extractBody(null, "application/json")).isEqualTo("[empty]");
        }

        @Test
        @DisplayName("returns [empty] for zero-length content")
        void extractBody_emptyContent_returnsEmpty() {
            assertThat(filter.extractBody(new byte[0], "application/json")).isEqualTo("[empty]");
        }

        @Test
        @DisplayName("returns [binary] for non-JSON content")
        void extractBody_binaryContent_returnsBinary() {
            byte[] content = new byte[]{0x00, 0x01, 0x02};
            String result = filter.extractBody(content, "image/png");
            assertThat(result).startsWith("[binary:");
        }

        @Test
        @DisplayName("returns body for JSON content")
        void extractBody_jsonContent_returnsBody() {
            byte[] content = "{\"name\":\"test\"}".getBytes();
            String result = filter.extractBody(content, "application/json");
            assertThat(result).isEqualTo("{\"name\":\"test\"}");
        }

        @Test
        @DisplayName("truncates body exceeding max length")
        void extractBody_longBody_truncates() {
            byte[] content = "x".repeat(RequestResponseLoggingFilter.MAX_BODY_LOG_LENGTH + 100).getBytes();
            String result = filter.extractBody(content, "application/json");
            assertThat(result).endsWith("...[truncated]");
            assertThat(result.length()).isLessThan(content.length);
        }

        @Test
        @DisplayName("returns [binary] for null content type")
        void extractBody_nullContentType_returnsBinary() {
            byte[] content = new byte[]{0x01};
            String result = filter.extractBody(content, null);
            assertThat(result).startsWith("[binary:");
        }
    }

    @Nested
    @DisplayName("sanitize")
    class SanitizeTests {

        @Test
        @DisplayName("returns [null] for null input")
        void sanitize_nullInput_returnsNull() {
            assertThat(filter.sanitize(null)).isEqualTo("[null]");
        }

        @Test
        @DisplayName("masks SA ID numbers in body")
        void sanitize_bodyWithIdNumber_masksIt() {
            String body = "{\"idNumber\":\"9001015009088\"}";
            String sanitized = filter.sanitize(body);
            // The PII masking converter should mask the ID number
            assertThat(sanitized).doesNotContain("9001015009088");
        }

        @Test
        @DisplayName("masks email addresses in body")
        void sanitize_bodyWithEmail_masksIt() {
            String body = "{\"email\":\"john@example.com\"}";
            String sanitized = filter.sanitize(body);
            assertThat(sanitized).doesNotContain("john@example.com");
        }

        @Test
        @DisplayName("passes through clean text unchanged")
        void sanitize_cleanText_unchanged() {
            String clean = "{\"status\":\"active\"}";
            assertThat(filter.sanitize(clean)).isEqualTo(clean);
        }
    }

    @Nested
    @DisplayName("doFilterInternal")
    class FilterChainTests {

        @Test
        @DisplayName("passes request through filter chain")
        void doFilter_normalRequest_passesThrough() throws Exception {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/test");
            request.setContentType("application/json");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            // Chain was invoked
            assertThat(chain.getRequest()).isNotNull();
        }
    }
}

package com.acmebank.onboarding.infrastructure.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

import jakarta.servlet.Filter;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityHeadersConfigTest {

    private SecurityHeadersConfig config;

    @BeforeEach
    void setUp() {
        config = new SecurityHeadersConfig();
    }

    @Nested
    @DisplayName("Security headers filter")
    class SecurityHeadersFilterTests {

        private Filter headersFilter;
        private MockHttpServletRequest request;
        private MockHttpServletResponse response;
        private MockFilterChain chain;

        @BeforeEach
        void setUp() {
            headersFilter = config.securityHeadersFilter();
            request = new MockHttpServletRequest();
            response = new MockHttpServletResponse();
            chain = new MockFilterChain();
        }

        @Test
        @DisplayName("sets X-Content-Type-Options to nosniff")
        void doFilter_setsContentTypeOptions() throws Exception {
            headersFilter.doFilter(request, response, chain);

            assertThat(response.getHeader("X-Content-Type-Options"))
                    .isEqualTo("nosniff");
        }

        @Test
        @DisplayName("sets X-Frame-Options to DENY")
        void doFilter_setsFrameOptions() throws Exception {
            headersFilter.doFilter(request, response, chain);

            assertThat(response.getHeader("X-Frame-Options"))
                    .isEqualTo("DENY");
        }

        @Test
        @DisplayName("sets X-XSS-Protection to 0 (CSP is primary defense)")
        void doFilter_setsXssProtection() throws Exception {
            headersFilter.doFilter(request, response, chain);

            assertThat(response.getHeader("X-XSS-Protection"))
                    .isEqualTo("0");
        }

        @Test
        @DisplayName("sets Strict-Transport-Security with 1-year max-age")
        void doFilter_setsHsts() throws Exception {
            headersFilter.doFilter(request, response, chain);

            assertThat(response.getHeader("Strict-Transport-Security"))
                    .isEqualTo("max-age=31536000; includeSubDomains");
        }

        @Test
        @DisplayName("sets Content-Security-Policy")
        void doFilter_setsCsp() throws Exception {
            headersFilter.doFilter(request, response, chain);

            assertThat(response.getHeader("Content-Security-Policy"))
                    .isEqualTo("default-src 'self'; frame-ancestors 'none'");
        }

        @Test
        @DisplayName("sets Cache-Control to no-store")
        void doFilter_setsCacheControl() throws Exception {
            headersFilter.doFilter(request, response, chain);

            assertThat(response.getHeader("Cache-Control"))
                    .isEqualTo("no-store");
        }

        @Test
        @DisplayName("sets Permissions-Policy to restrict browser features")
        void doFilter_setsPermissionsPolicy() throws Exception {
            headersFilter.doFilter(request, response, chain);

            assertThat(response.getHeader("Permissions-Policy"))
                    .isEqualTo("camera=(), microphone=(), geolocation=()");
        }

        @Test
        @DisplayName("sets Referrer-Policy to strict-origin-when-cross-origin")
        void doFilter_setsReferrerPolicy() throws Exception {
            headersFilter.doFilter(request, response, chain);

            assertThat(response.getHeader("Referrer-Policy"))
                    .isEqualTo("strict-origin-when-cross-origin");
        }

        @Test
        @DisplayName("continues filter chain after setting headers")
        void doFilter_continuesChain() throws Exception {
            headersFilter.doFilter(request, response, chain);

            // MockFilterChain stores request/response when doFilter is called
            assertThat(chain.getRequest()).isNotNull();
            assertThat(chain.getResponse()).isNotNull();
        }
    }

    @Nested
    @DisplayName("CORS filter")
    class CorsFilterTests {

        private CorsFilter corsFilter;

        @BeforeEach
        void setUp() {
            corsFilter = config.corsFilter(java.util.List.of(
                    "http://localhost:3000",
                    "http://localhost:4200",
                    "http://localhost:5173"));
        }

        @Test
        @DisplayName("creates CorsFilter bean")
        void corsFilter_isNotNull() {
            assertThat(corsFilter).isNotNull();
        }

        @Test
        @DisplayName("allows localhost:3000 origin (React dev server)")
        void corsFilter_allowsLocalhostReact() throws Exception {
            MockHttpServletResponse response = performCorsRequest("http://localhost:3000");

            assertThat(response.getHeader("Access-Control-Allow-Origin"))
                    .isEqualTo("http://localhost:3000");
        }

        @Test
        @DisplayName("allows localhost:4200 origin (Angular dev server)")
        void corsFilter_allowsLocalhostAngular() throws Exception {
            MockHttpServletResponse response = performCorsRequest("http://localhost:4200");

            assertThat(response.getHeader("Access-Control-Allow-Origin"))
                    .isEqualTo("http://localhost:4200");
        }

        @Test
        @DisplayName("allows localhost:5173 origin (Vite dev server)")
        void corsFilter_allowsLocalhostVite() throws Exception {
            MockHttpServletResponse response = performCorsRequest("http://localhost:5173");

            assertThat(response.getHeader("Access-Control-Allow-Origin"))
                    .isEqualTo("http://localhost:5173");
        }

        @Test
        @DisplayName("rejects disallowed origin")
        void corsFilter_disallowedOrigin_noAccessControlHeader() throws Exception {
            MockHttpServletResponse response = performCorsRequest("http://evil.com");

            assertThat(response.getHeader("Access-Control-Allow-Origin")).isNull();
        }

        @Test
        @DisplayName("preflight request returns allowed methods")
        void corsFilter_preflightRequest_returnsAllowedMethods() throws Exception {
            MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/test");
            request.addHeader("Origin", "http://localhost:3000");
            request.addHeader("Access-Control-Request-Method", "POST");
            MockHttpServletResponse response = new MockHttpServletResponse();

            corsFilter.doFilter(request, response, new MockFilterChain());

            String allowedMethods = response.getHeader("Access-Control-Allow-Methods");
            assertThat(allowedMethods).contains("GET");
            assertThat(allowedMethods).contains("POST");
            assertThat(allowedMethods).contains("PUT");
            assertThat(allowedMethods).contains("DELETE");
            assertThat(allowedMethods).contains("OPTIONS");
        }

        @Test
        @DisplayName("preflight request returns allowed headers")
        void corsFilter_preflightRequest_returnsAllowedHeaders() throws Exception {
            MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/test");
            request.addHeader("Origin", "http://localhost:3000");
            request.addHeader("Access-Control-Request-Method", "POST");
            // Request all headers we want to verify are allowed
            request.addHeader("Access-Control-Request-Headers",
                    "Authorization,Content-Type,X-Correlation-ID,Idempotency-Key,Accept,Origin");
            MockHttpServletResponse response = new MockHttpServletResponse();

            corsFilter.doFilter(request, response, new MockFilterChain());

            String allowedHeaders = response.getHeader("Access-Control-Allow-Headers");
            assertThat(allowedHeaders).contains("Authorization");
            assertThat(allowedHeaders).contains("Content-Type");
            assertThat(allowedHeaders).contains("X-Correlation-ID");
            assertThat(allowedHeaders).contains("Idempotency-Key");
            assertThat(allowedHeaders).contains("Accept");
            assertThat(allowedHeaders).contains("Origin");
        }

        @Test
        @DisplayName("allows credentials (cookies and Authorization header)")
        void corsFilter_allowsCredentials_headerIsTrue() throws Exception {
            MockHttpServletResponse response = performCorsRequest("http://localhost:3000");

            assertThat(response.getHeader("Access-Control-Allow-Credentials"))
                    .isEqualTo("true");
        }

        @Test
        @DisplayName("preflight max-age is 3600 seconds")
        void corsFilter_maxAge_is3600() throws Exception {
            MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/test");
            request.addHeader("Origin", "http://localhost:3000");
            request.addHeader("Access-Control-Request-Method", "GET");
            MockHttpServletResponse response = new MockHttpServletResponse();

            corsFilter.doFilter(request, response, new MockFilterChain());

            assertThat(response.getHeader("Access-Control-Max-Age"))
                    .isEqualTo("3600");
        }

        @Test
        @DisplayName("exposes X-Correlation-ID response header")
        void corsFilter_exposesCorrelationIdHeader() throws Exception {
            MockHttpServletResponse response = performCorsRequest("http://localhost:3000");

            String exposed = response.getHeader("Access-Control-Expose-Headers");
            assertThat(exposed).contains("X-Correlation-ID");
        }

        private MockHttpServletResponse performCorsRequest(String origin) throws Exception {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");
            request.addHeader("Origin", origin);
            MockHttpServletResponse response = new MockHttpServletResponse();
            corsFilter.doFilter(request, response, new MockFilterChain());
            return response;
        }
    }
}

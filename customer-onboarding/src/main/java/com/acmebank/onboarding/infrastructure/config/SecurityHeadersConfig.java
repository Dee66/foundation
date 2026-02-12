package com.acmebank.onboarding.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Configures HTTP security headers and CORS for all responses.
 *
 * <p>CORS origins are configurable per profile via {@code cors.allowed-origins}
 * in application.yml. Defaults to localhost dev ports for React (3000),
 * Angular (4200), and Vite (5173).</p>
 *
 * <p>Headers follow OWASP best practices. After ADR-005 (Authentication Strategy),
 * replace with Spring Security's SecurityFilterChain.</p>
 */
@Configuration
public class SecurityHeadersConfig {

    @Bean
    Filter securityHeadersFilter() {
        return new Filter() {
            @Override
            public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
                    throws IOException, ServletException {
                HttpServletResponse httpResponse = (HttpServletResponse) response;

                httpResponse.setHeader("X-Content-Type-Options", "nosniff");
                httpResponse.setHeader("X-Frame-Options", "DENY");
                httpResponse.setHeader("X-XSS-Protection", "0");
                httpResponse.setHeader("Strict-Transport-Security",
                        "max-age=31536000; includeSubDomains");
                httpResponse.setHeader("Content-Security-Policy",
                        "default-src 'self'; frame-ancestors 'none'");
                httpResponse.setHeader("Cache-Control", "no-store");
                httpResponse.setHeader("Permissions-Policy",
                        "camera=(), microphone=(), geolocation=()");
                httpResponse.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

                chain.doFilter(request, response);
            }
        };
    }

    /**
     * CORS configuration. Origins configurable via {@code cors.allowed-origins}.
     *
     * @param allowedOrigins comma-separated list of allowed origins from config
     */
    @Bean
    CorsFilter corsFilter(
            @Value("${cors.allowed-origins:http://localhost:3000,http://localhost:4200,http://localhost:5173}")
            final List<String> allowedOrigins) {

        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(allowedOrigins);

        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));

        config.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "X-Correlation-ID",
                "Idempotency-Key",
                "Accept",
                "Origin"
        ));

        config.setExposedHeaders(List.of(
                "X-Correlation-ID"
        ));

        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}

package com.acmebank.onboarding.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security configuration — scaffolding for future authentication.
 *
 * <p>Currently permits all requests. Will be locked down after ADR-005
 * (Authentication Strategy) is decided. The configuration establishes:
 * <ul>
 *   <li>Stateless session management (no HTTP sessions)</li>
 *   <li>CSRF disabled (stateless API, CSRF token not applicable)</li>
 *   <li>All endpoints accessible (placeholder until auth is implemented)</li>
 * </ul>
 *
 * <p>Security headers are handled separately by {@link SecurityHeadersConfig}.
 *
 * @see SecurityHeadersConfig
 */
@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(WebSecurityConfig.class);

    /**
     * Defines the HTTP security filter chain.
     *
     * <p>Post ADR-005, this will be updated to enforce authentication
     * (JWT, OAuth2, or session-based) and role-based access control.
     *
     * @param http the {@link HttpSecurity} builder
     * @return the configured {@link SecurityFilterChain}
     * @throws Exception if configuration fails
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        log.info("Configuring security filter chain (permissive — pending ADR-005)");

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .anyRequest().permitAll());

        return http.build();
    }
}

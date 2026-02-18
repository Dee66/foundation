package com.acmebank.onboarding.infrastructure.config;

import com.acmebank.onboarding.infrastructure.web.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.XXssProtectionHeaderWriter;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Single security configuration: sessions, CSRF, CORS, and OWASP response headers.
 *
 * <p>Defaults to deny-all: only actuator health and info endpoints are permitted without
 * authentication. Future controllers must be explicitly allowed here or via ADR-005 auth strategy.
 * CORS origins are configurable per profile via {@code cors.allowed-origins} in application.yml.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(CorsProperties.class)
public class WebSecurityConfig {

  private static final Logger log = LoggerFactory.getLogger(WebSecurityConfig.class);

  /**
   * HTTP security chain: OWASP headers, CORS, stateless sessions, deny-by-default authorization.
   */
  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http, CorsProperties corsProperties, ObjectMapper objectMapper)
      throws Exception {
    log.info("Configuring security filter chain (deny-by-default)");

    http.csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(
                        "/actuator/health",
                        "/actuator/health/**",
                        "/actuator/info",
                        "/actuator/prometheus",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html")
                    .permitAll()
                    .anyRequest()
                    .denyAll())
        .exceptionHandling(
            ex ->
                ex.accessDeniedHandler(
                        (request, response, accessDeniedException) ->
                            writeErrorResponse(
                                response,
                                403,
                                "Forbidden",
                                "Access denied",
                                request.getRequestURI(),
                                objectMapper))
                    .authenticationEntryPoint(
                        (request, response, authException) ->
                            writeErrorResponse(
                                response,
                                401,
                                "Unauthorized",
                                "Authentication required",
                                request.getRequestURI(),
                                objectMapper)))
        .headers(
            headers -> {
              headers.contentTypeOptions(Customizer.withDefaults());
              headers.frameOptions(frame -> frame.deny());
              headers.xssProtection(
                  xss -> xss.headerValue(XXssProtectionHeaderWriter.HeaderValue.DISABLED));
              headers.httpStrictTransportSecurity(
                  hsts ->
                      hsts.includeSubDomains(true)
                          .maxAgeInSeconds(31536000)
                          .requestMatcher(AnyRequestMatcher.INSTANCE));
              headers.contentSecurityPolicy(
                  csp ->
                      csp.policyDirectives(
                          "default-src 'self'; form-action 'none'; frame-ancestors 'none'"));
              headers.cacheControl(Customizer.withDefaults());
              headers.permissionsPolicy(
                  permissions -> permissions.policy("camera=(), microphone=(), geolocation=()"));
              headers.referrerPolicy(
                  referrer ->
                      referrer.policy(
                          ReferrerPolicyHeaderWriter.ReferrerPolicy
                              .STRICT_ORIGIN_WHEN_CROSS_ORIGIN));
            })
        .cors(cors -> cors.configurationSource(corsConfigurationSource(corsProperties)));

    return http.build();
  }

  /** Builds CORS configuration from externalized properties. */
  CorsConfigurationSource corsConfigurationSource(CorsProperties corsProperties) {
    CorsConfiguration config = new CorsConfiguration();
    if (corsProperties.allowedOrigins().contains("*")) {
      throw new IllegalStateException(
          "Wildcard '*' origin is incompatible with allowCredentials=true");
    }
    config.setAllowedOrigins(corsProperties.allowedOrigins());
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(
        List.of(
            "Authorization",
            "Content-Type",
            "X-Correlation-ID",
            "Idempotency-Key",
            "Accept",
            "Origin"));
    config.setExposedHeaders(List.of("X-Correlation-ID"));
    config.setAllowCredentials(true);
    config.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
  }

  /** Writes a JSON error response matching {@code ErrorResponse} shape for security rejections. */
  private static void writeErrorResponse(
      jakarta.servlet.http.HttpServletResponse response,
      int status,
      String error,
      String message,
      String path,
      ObjectMapper mapper)
      throws IOException {
    response.setStatus(status);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);

    String correlationId =
        MDC.get(com.acmebank.onboarding.infrastructure.web.CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
    if (correlationId == null) {
      correlationId = java.util.UUID.randomUUID().toString();
    }
    ErrorResponse errorResponse =
        new ErrorResponse(
            Instant.now(),
            status,
            error,
            message,
            path,
            correlationId,
            List.of());

    // writeValueAsString + explicit flush guarantees bytes are committed before the container
    // closes the response after the security filter chain exits.
    response.getWriter().write(mapper.writeValueAsString(errorResponse));
    response.getWriter().flush();
  }
}

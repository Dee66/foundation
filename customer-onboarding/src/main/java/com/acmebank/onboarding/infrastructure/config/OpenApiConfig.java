package com.acmebank.onboarding.infrastructure.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

/**
 * OpenAPI 3.0 metadata, security scheme placeholder, and server definitions.
 *
 * <p>Swagger UI is available at {@code /swagger-ui.html}; the spec at {@code /v3/api-docs}.
 */
@Configuration
public class OpenApiConfig {

  /** API metadata and Bearer JWT security scheme placeholder (pending ADR-005). */
  @Bean
  OpenAPI customerOnboardingOpenApi() {
    return new OpenAPI().info(apiInfo()).servers(apiServers()).components(securityComponents());
  }

  private Info apiInfo() {
    return new Info()
        .title("Customer Onboarding API")
        .description("Acmebank Bank customer onboarding service.")
        .version("0.1.0-SNAPSHOT")
        .contact(new Contact().name("Acmebank Engineering").email("engineering@acmebankbank.co.za"))
        .license(new License().name("Proprietary").url("https://www.acmebankbank.co.za"));
  }

  private List<Server> apiServers() {
    return List.of(new Server().url("/").description("Current server"));
  }

  /** Bearer JWT placeholder; may become OAuth2 after ADR-005. */
  private Components securityComponents() {
    return new Components()
        .addSecuritySchemes(
            "bearerAuth",
            new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description(
                    "JWT token issued by the identity provider. "
                        + "Authentication strategy pending ADR-005."));
  }
}

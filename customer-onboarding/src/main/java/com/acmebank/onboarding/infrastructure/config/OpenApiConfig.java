package com.acmebank.onboarding.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI 3.0 configuration for the Customer Onboarding API.
 *
 * <p>Configures API metadata, security scheme placeholders, and server definitions.
 * The actual security enforcement will be wired after ADR-005 (Authentication Strategy)
 * is decided. This config ensures Swagger UI is functional from day one.</p>
 *
 * <p>SpringDoc auto-discovers controllers annotated with {@code @RestController}
 * and generates the OpenAPI spec at {@code /v3/api-docs}.</p>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Builds the OpenAPI specification with API metadata and a Bearer token
     * security scheme placeholder.
     *
     * @return configured {@link OpenAPI} definition
     */
    @Bean
    OpenAPI customerOnboardingOpenApi() {
        return new OpenAPI()
                .info(apiInfo())
                .servers(apiServers())
                .components(securityComponents());
    }

    private Info apiInfo() {
        return new Info()
                .title("Customer Onboarding API")
                .description("Acmebank Bank customer onboarding service. "
                        + "Handles identity verification, document capture, "
                        + "biometric verification, and account provisioning.")
                .version("0.1.0-SNAPSHOT")
                .contact(new Contact()
                        .name("Acmebank Engineering")
                        .email("engineering@acmebankbank.co.za"))
                .license(new License()
                        .name("Proprietary")
                        .url("https://www.acmebankbank.co.za"));
    }

    private List<Server> apiServers() {
        return List.of(
                new Server()
                        .url("http://localhost:8080")
                        .description("Local development"),
                new Server()
                        .url("https://onboarding-staging.acmebankbank.co.za")
                        .description("Staging environment"),
                new Server()
                        .url("https://onboarding.acmebankbank.co.za")
                        .description("Production environment")
        );
    }

    /**
     * Security scheme placeholder — Bearer JWT.
     *
     * <p>After ADR-005 (Authentication Strategy) is resolved, this may change
     * to OAuth2 with specific flows, or remain as simple Bearer depending on
     * the identity provider integration chosen.</p>
     */
    private Components securityComponents() {
        return new Components()
                .addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT token issued by the identity provider. "
                                        + "Authentication strategy pending ADR-005."));
    }
}

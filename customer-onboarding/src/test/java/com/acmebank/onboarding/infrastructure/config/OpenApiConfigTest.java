package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link OpenApiConfig}.
 */
@DisplayName("OpenApiConfig")
class OpenApiConfigTest {

    private OpenApiConfig config;
    private OpenAPI openApi;

    @BeforeEach
    void setUp() {
        config = new OpenApiConfig();
        openApi = config.customerOnboardingOpenApi();
    }

    @Nested
    @DisplayName("API Info")
    class ApiInfoTests {

        @Test
        @DisplayName("sets API title")
        void customerOnboardingOpenApi_setsTitle() {
            assertThat(openApi.getInfo().getTitle())
                    .isEqualTo("Customer Onboarding API");
        }

        @Test
        @DisplayName("sets API version as snapshot")
        void customerOnboardingOpenApi_setsVersion() {
            assertThat(openApi.getInfo().getVersion())
                    .isEqualTo("0.1.0-SNAPSHOT");
        }

        @Test
        @DisplayName("sets description mentioning core capabilities")
        void customerOnboardingOpenApi_hasDescription() {
            assertThat(openApi.getInfo().getDescription())
                    .contains("identity verification")
                    .contains("biometric verification")
                    .contains("document capture");
        }

        @Test
        @DisplayName("sets contact information")
        void customerOnboardingOpenApi_setsContact() {
            assertThat(openApi.getInfo().getContact().getName())
                    .isEqualTo("Acmebank Engineering");
            assertThat(openApi.getInfo().getContact().getEmail())
                    .isNotBlank();
        }

        @Test
        @DisplayName("sets proprietary license")
        void customerOnboardingOpenApi_setsLicense() {
            assertThat(openApi.getInfo().getLicense().getName())
                    .isEqualTo("Proprietary");
        }
    }

    @Nested
    @DisplayName("Servers")
    class ServerTests {

        @Test
        @DisplayName("defines three server environments")
        void customerOnboardingOpenApi_hasThreeServers() {
            assertThat(openApi.getServers()).hasSize(3);
        }

        @Test
        @DisplayName("includes localhost for development")
        void customerOnboardingOpenApi_hasLocalhostServer() {
            assertThat(openApi.getServers())
                    .anyMatch(s -> s.getUrl().contains("localhost"));
        }

        @Test
        @DisplayName("includes staging server")
        void customerOnboardingOpenApi_hasStagingServer() {
            assertThat(openApi.getServers())
                    .anyMatch(s -> s.getDescription().toLowerCase().contains("staging"));
        }

        @Test
        @DisplayName("includes production server")
        void customerOnboardingOpenApi_hasProductionServer() {
            assertThat(openApi.getServers())
                    .anyMatch(s -> s.getDescription().toLowerCase().contains("production"));
        }
    }

    @Nested
    @DisplayName("Security Scheme")
    class SecuritySchemeTests {

        @Test
        @DisplayName("defines bearerAuth security scheme")
        void customerOnboardingOpenApi_hasBearerAuthScheme() {
            assertThat(openApi.getComponents().getSecuritySchemes())
                    .containsKey("bearerAuth");
        }

        @Test
        @DisplayName("bearerAuth uses HTTP bearer type")
        void customerOnboardingOpenApi_bearerSchemeIsHttpBearer() {
            SecurityScheme scheme = openApi.getComponents()
                    .getSecuritySchemes().get("bearerAuth");
            assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
            assertThat(scheme.getScheme()).isEqualTo("bearer");
        }

        @Test
        @DisplayName("bearerAuth specifies JWT format")
        void customerOnboardingOpenApi_bearerSchemeUsesJwt() {
            SecurityScheme scheme = openApi.getComponents()
                    .getSecuritySchemes().get("bearerAuth");
            assertThat(scheme.getBearerFormat()).isEqualTo("JWT");
        }

        @Test
        @DisplayName("bearerAuth has description referencing ADR-005")
        void customerOnboardingOpenApi_bearerSchemeReferencesAdr() {
            SecurityScheme scheme = openApi.getComponents()
                    .getSecuritySchemes().get("bearerAuth");
            assertThat(scheme.getDescription()).contains("ADR-005");
        }
    }
}

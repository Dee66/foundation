package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@DisplayName("WebSecurityConfig")
class WebSecurityConfigTest {

    @Test
    @DisplayName("has required Spring Security annotations")
    void class_hasRequiredAnnotations() {
        assertThat(WebSecurityConfig.class.isAnnotationPresent(Configuration.class))
            .as("@Configuration annotation")
            .isTrue();
        assertThat(WebSecurityConfig.class.isAnnotationPresent(EnableWebSecurity.class))
            .as("@EnableWebSecurity annotation")
            .isTrue();
    }

    @Test
    @DisplayName("declares securityFilterChain bean method")
    void class_declaresFilterChainMethod() throws NoSuchMethodException {
        var method = WebSecurityConfig.class.getDeclaredMethod(
            "securityFilterChain",
            org.springframework.security.config.annotation.web.builders.HttpSecurity.class);
        assertThat(method).isNotNull();
        assertThat(method.getReturnType().getSimpleName()).isEqualTo("SecurityFilterChain");
    }
}

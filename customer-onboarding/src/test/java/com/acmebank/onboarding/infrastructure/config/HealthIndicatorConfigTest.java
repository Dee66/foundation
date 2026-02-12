package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tests for {@link HealthIndicatorConfig} annotation presence and structure.
 *
 * <p>The actual bean creation requires a CircuitBreakerRegistry, so we verify configuration
 * annotations and bean method declarations rather than creating real health indicators.
 */
@DisplayName("HealthIndicatorConfig")
class HealthIndicatorConfigTest {

  @Nested
  @DisplayName("Annotations")
  class AnnotationTests {

    @Test
    @DisplayName("is annotated with @Configuration")
    void class_hasConfigurationAnnotation() {
      assertThat(HealthIndicatorConfig.class.isAnnotationPresent(Configuration.class)).isTrue();
    }
  }

  @Nested
  @DisplayName("Bean methods")
  class BeanMethodTests {

    @Test
    @DisplayName("declares dhaIdentityHealthIndicator bean method")
    void class_declaresDhaIdentityHealthIndicatorBeanMethod() throws NoSuchMethodException {
      var method =
          HealthIndicatorConfig.class.getDeclaredMethod(
              "dhaIdentityHealthIndicator", CircuitBreakerRegistry.class);

      assertThat(method.isAnnotationPresent(Bean.class)).isTrue();
    }

    @Test
    @DisplayName("declares cifServiceHealthIndicator bean method")
    void class_declaresCifServiceHealthIndicatorBeanMethod() throws NoSuchMethodException {
      var method =
          HealthIndicatorConfig.class.getDeclaredMethod(
              "cifServiceHealthIndicator", CircuitBreakerRegistry.class);

      assertThat(method.isAnnotationPresent(Bean.class)).isTrue();
    }

    @Test
    @DisplayName("declares biometricHealthIndicator bean method")
    void class_declaresBiometricHealthIndicatorBeanMethod() throws NoSuchMethodException {
      var method =
          HealthIndicatorConfig.class.getDeclaredMethod(
              "biometricHealthIndicator", CircuitBreakerRegistry.class);

      assertThat(method.isAnnotationPresent(Bean.class)).isTrue();
    }

    @Test
    @DisplayName("all bean methods accept CircuitBreakerRegistry parameter")
    void class_allBeanMethodsAcceptRegistry() {
      var methods = HealthIndicatorConfig.class.getDeclaredMethods();
      var beanMethods =
          java.util.Arrays.stream(methods).filter(m -> m.isAnnotationPresent(Bean.class)).toList();

      assertThat(beanMethods).isNotEmpty();
      for (var method : beanMethods) {
        assertThat(method.getParameterTypes())
            .as("Bean method %s should accept CircuitBreakerRegistry", method.getName())
            .containsExactly(CircuitBreakerRegistry.class);
      }
    }

    @Test
    @DisplayName("has exactly 3 bean methods")
    void class_hasThreeBeanMethods() {
      var methods = HealthIndicatorConfig.class.getDeclaredMethods();
      long beanCount =
          java.util.Arrays.stream(methods).filter(m -> m.isAnnotationPresent(Bean.class)).count();

      assertThat(beanCount).isEqualTo(3);
    }
  }
}

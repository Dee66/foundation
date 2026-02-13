package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("HttpClientProperties")
class HttpClientPropertiesTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Nested
  @DisplayName("validation")
  class ValidationTests {

    @Test
    @DisplayName("positive values pass validation")
    void validate_positiveValues_noViolations() {
      var props = new HttpClientProperties(5000, 10000);

      var violations = VALIDATOR.validate(props);
      assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("zero connectTimeout fails validation")
    void validate_zeroConnectTimeout_hasViolation() {
      var props = new HttpClientProperties(0, 10000);

      var violations = VALIDATOR.validate(props);
      assertThat(violations).hasSize(1);
      assertThat(violations.iterator().next().getPropertyPath().toString())
          .isEqualTo("connectTimeoutMs");
    }

    @Test
    @DisplayName("negative readTimeout fails validation")
    void validate_negativeReadTimeout_hasViolation() {
      var props = new HttpClientProperties(5000, -1);

      var violations = VALIDATOR.validate(props);
      assertThat(violations).hasSize(1);
      assertThat(violations.iterator().next().getPropertyPath().toString())
          .isEqualTo("readTimeoutMs");
    }

    @Test
    @DisplayName("both zero fails validation with two violations")
    void validate_bothZero_hasTwoViolations() {
      var props = new HttpClientProperties(0, 0);

      var violations = VALIDATOR.validate(props);
      assertThat(violations).hasSize(2);
    }
  }

}

package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("AwsProperties")
class AwsPropertiesTest {

  private static final Validator validator =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Nested
  @DisplayName("Validation")
  class ValidationTests {

    @Test
    @DisplayName("valid region and endpoint passes validation")
    void validate_validRegionAndEndpoint_noViolations() {
      var props = new AwsProperties("af-south-1", "http://localhost:4566");

      Set<ConstraintViolation<AwsProperties>> violations = validator.validate(props);

      assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("null region fails validation")
    void validate_nullRegion_reportsViolation() {
      var props = new AwsProperties(null, "");

      Set<ConstraintViolation<AwsProperties>> violations = validator.validate(props);

      assertThat(violations).hasSize(1);
      assertThat(violations.iterator().next().getPropertyPath().toString()).isEqualTo("region");
    }

    @Test
    @DisplayName("blank region fails validation")
    void validate_blankRegion_reportsViolation() {
      var props = new AwsProperties("   ", "");

      Set<ConstraintViolation<AwsProperties>> violations = validator.validate(props);

      assertThat(violations).hasSize(1);
      assertThat(violations.iterator().next().getMessage())
          .isEqualTo("AWS region must be set (e.g., af-south-1)");
    }

    @Test
    @DisplayName("empty region fails validation")
    void validate_emptyRegion_reportsViolation() {
      var props = new AwsProperties("", "");

      Set<ConstraintViolation<AwsProperties>> violations = validator.validate(props);

      assertThat(violations).hasSize(1);
    }

    @Test
    @DisplayName("endpoint can be empty (production default)")
    void validate_emptyEndpoint_noViolations() {
      var props = new AwsProperties("af-south-1", "");

      Set<ConstraintViolation<AwsProperties>> violations = validator.validate(props);

      assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("endpoint can be null")
    void validate_nullEndpoint_noViolations() {
      var props = new AwsProperties("af-south-1", null);

      Set<ConstraintViolation<AwsProperties>> violations = validator.validate(props);

      assertThat(violations).isEmpty();
    }
  }

}

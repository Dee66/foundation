package com.acmebank.onboarding.infrastructure.config;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

/** Tests for {@link CorsProperties} record construction, defaults, and Jakarta validation. */
@DisplayName("CorsProperties")
class CorsPropertiesTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Nested
  @DisplayName("construction")
  class ConstructionTests {

    @Test
    @DisplayName("returns unmodifiable list")
    void constructor_withOrigins_returnsUnmodifiableList() {
      var props = new CorsProperties(List.of("http://localhost:3000"));

      assertThat(props.allowedOrigins()).isUnmodifiable();
    }
  }

  @Nested
  @DisplayName("validation")
  class ValidationTests {

    @Test
    @DisplayName("accepts non-empty list")
    void validate_nonEmptyList_passesValidation() {
      var props = new CorsProperties(List.of("http://localhost:3000"));

      var violations = VALIDATOR.validate(props);

      assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("accepts empty list (deny-all default)")
    void validate_emptyList_passesValidation() {
      var props = new CorsProperties(List.of());

      var violations = VALIDATOR.validate(props);

      assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("null becomes empty list (safe fallback)")
    void validate_nullList_normalizesToEmptyList() {
      var props = new CorsProperties(null);

      assertThat(props.allowedOrigins()).isEmpty();
      assertThat(VALIDATOR.validate(props)).isEmpty();
    }
  }

}

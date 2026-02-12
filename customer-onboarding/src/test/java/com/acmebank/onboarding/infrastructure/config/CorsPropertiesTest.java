package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests for {@link CorsProperties} record construction, defaults, and Jakarta validation. */
@DisplayName("CorsProperties")
class CorsPropertiesTest {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Nested
  @DisplayName("construction")
  class ConstructionTests {

    @Test
    @DisplayName("stores allowed origins")
    void constructor_withOrigins_storesOrigins() {
      var origins = List.of("http://localhost:3000", "https://app.acmebank.co.za");
      var props = new CorsProperties(origins);

      assertThat(props.allowedOrigins())
          .containsExactly("http://localhost:3000", "https://app.acmebank.co.za");
    }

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
    @DisplayName("rejects empty list")
    void validate_emptyList_failsValidation() {
      var props = new CorsProperties(List.of());

      var violations = VALIDATOR.validate(props);

      assertThat(violations).hasSize(1);
      assertThat(violations.iterator().next().getPropertyPath().toString())
          .isEqualTo("allowedOrigins");
    }

    @Test
    @DisplayName("rejects null list")
    void validate_nullList_failsValidation() {
      var props = new CorsProperties(null);

      var violations = VALIDATOR.validate(props);

      assertThat(violations).isNotEmpty();
    }
  }

  @Nested
  @DisplayName("record semantics")
  class RecordSemanticsTests {

    @Test
    @DisplayName("equals and hashCode based on allowedOrigins")
    void equals_sameOrigins_areEqual() {
      var a = new CorsProperties(List.of("http://localhost:3000"));
      var b = new CorsProperties(List.of("http://localhost:3000"));

      assertThat(a).isEqualTo(b);
      assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("toString includes origins")
    void toString_includesOrigins() {
      var props = new CorsProperties(List.of("http://localhost:3000"));

      assertThat(props.toString()).contains("localhost:3000");
    }
  }
}

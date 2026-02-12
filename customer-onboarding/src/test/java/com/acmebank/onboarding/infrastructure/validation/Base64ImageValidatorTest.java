package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Base64;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link Base64ImageValidator}.
 *
 */
@DisplayName("Base64ImageValidator")
class Base64ImageValidatorTest {

  private Validator validator;

  @BeforeEach
  void setUp() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @Test
  void isValid_validBase64_passes() {
    String valid = Base64.getEncoder().encodeToString("test image data".getBytes());
    assertThat(validator.validate(new Rec(valid))).isEmpty();
  }

  @Test
  void isValid_null_passes() {
    assertThat(validator.validate(new Rec(null))).isEmpty();
  }

  @Test
  void isValid_blank_passes() {
    assertThat(validator.validate(new Rec("   "))).isEmpty();
  }

  @Test
  void isValid_empty_passes() {
    assertThat(validator.validate(new Rec(""))).isEmpty();
  }

  @Test
  void isValid_invalidBase64_fails() {
    Set<ConstraintViolation<Rec>> v = validator.validate(new Rec("not-valid-base64!@#$"));
    assertThat(v).hasSize(1);
    assertThat(v.iterator().next().getMessage()).contains("Invalid image format");
  }

  @Test
  void isValid_trailingGarbage_fails() {
    assertThat(validator.validate(new Rec("SGVsbG8gV29ybGQ=!@#"))).hasSize(1);
  }

  @Test
  void isValid_lineBreaks_fails() {
    assertThat(validator.validate(new Rec("SGVsbG8g\nV29ybGQ="))).hasSize(1);
  }

  @Test
  void isValid_largeValidBase64_passes() {
    String large = Base64.getEncoder().encodeToString(new byte[10000]);
    assertThat(validator.validate(new Rec(large))).isEmpty();
  }

  @Test
  void isValid_paddedBase64_passes() {
    String padded = Base64.getEncoder().encodeToString("ab".getBytes());
    assertThat(validator.validate(new Rec(padded))).isEmpty();
  }

  record Rec(@Base64Image String image) {}
}

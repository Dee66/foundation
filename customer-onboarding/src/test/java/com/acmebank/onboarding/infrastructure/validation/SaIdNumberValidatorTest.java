package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("SaIdNumberValidator")
class SaIdNumberValidatorTest {

  private Validator validator;

  @BeforeEach
  void setUp() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @Test
  void isValid_valid13DigitId_passes() {
    TestRecord record = new TestRecord("8001015009087");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_null_passes() {
    TestRecord record = new TestRecord(null);

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_blank_passes() {
    TestRecord record = new TestRecord("   ");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_containsLetters_fails() {
    TestRecord record = new TestRecord("800101500908A");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
    assertThat(violations.iterator().next().getMessage())
        .contains("Invalid South African ID number format");
  }

  @Test
  void isValid_tooShort_fails() {
    TestRecord record = new TestRecord("123456789012");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_tooLong_fails() {
    TestRecord record = new TestRecord("12345678901234");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_specialCharacters_fails() {
    TestRecord record = new TestRecord("8001015009-87");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_containsSpaces_fails() {
    TestRecord record = new TestRecord("800101 5009087");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_validLuhnCheckDigit_passes() {
    // 8001015009087 has a valid Luhn check digit (7)
    TestRecord record = new TestRecord("8001015009087");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_invalidLuhnCheckDigit_fails() {
    // 8001015009086 - same as valid ID but last digit changed (6 instead of 7)
    TestRecord record = new TestRecord("8001015009086");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  record TestRecord(@SaIdNumber String idNumber) {}
}

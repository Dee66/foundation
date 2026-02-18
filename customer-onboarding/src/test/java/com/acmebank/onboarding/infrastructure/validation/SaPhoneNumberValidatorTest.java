package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("SaPhoneNumberValidator")
class SaPhoneNumberValidatorTest {

  private Validator validator;

  @BeforeEach
  void setUp() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @Test
  void isValid_localFormat_passes() {
    TestRecord record = new TestRecord("0821234567");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_internationalFormat_passes() {
    TestRecord record = new TestRecord("+27821234567");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_internationalWithSpaces_passes() {
    TestRecord record = new TestRecord("+27 82 123 4567");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_localWithSpaces_passes() {
    TestRecord record = new TestRecord("082 123 4567");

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
  void isValid_tooShort_fails() {
    TestRecord record = new TestRecord("082123");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_containsLetters_fails() {
    TestRecord record = new TestRecord("082123456A");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_invalidPrefix_fails() {
    TestRecord record = new TestRecord("1821234567");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_containsDashes_fails() {
    TestRecord record = new TestRecord("082-123-4567");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_empty_passes() {
    // Empty string passes isBlank() and returns true
    TestRecord record = new TestRecord("");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_internationalPrefixOnly_fails() {
    // "+27" alone is too short (only 3 chars after normalization)
    TestRecord record = new TestRecord("+27");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_localPrefixOnly_fails() {
    // "0" alone is too short
    TestRecord record = new TestRecord("0");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_tooLong_fails() {
    // 10 digits after prefix (should be exactly 9)
    TestRecord record = new TestRecord("08212345678");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_containsParentheses_fails() {
    TestRecord record = new TestRecord("(082) 123 4567");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_internationalDiallingPrefix00x_fails() {
    // SA numbers starting with 00 are invalid: 00 is the international dialling prefix
    TestRecord record = new TestRecord("0012345678");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_localFormatFirstSubscriberDigitZero_fails() {
    // First subscriber digit (after leading 0) must be 1-9; 00x is not a valid SA area code
    TestRecord record = new TestRecord("0001234567");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  record TestRecord(@SaPhoneNumber String phoneNumber) {}
}

package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DocumentReferenceValidatorTest {

  private Validator validator;

  @BeforeEach
  void setUp() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @Test
  void isValid_validUuid_passes() {
    String validUuid = UUID.randomUUID().toString();
    TestRecord record = new TestRecord(validUuid);

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).isEmpty();
  }

  @Test
  void isValid_standardUuidFormat_passes() {
    TestRecord record = new TestRecord("550e8400-e29b-41d4-a716-446655440000");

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
  void isValid_invalidFormat_fails() {
    TestRecord record = new TestRecord("not-a-uuid");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
    assertThat(violations.iterator().next().getMessage())
        .contains("Invalid document reference");
  }

  @Test
  void isValid_invalidCharacters_fails() {
    TestRecord record = new TestRecord("550e8400-e29b-41d4-a716-44665544000Z");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_wrongLength_fails() {
    TestRecord record = new TestRecord("550e8400-e29b-41d4-a716");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  @Test
  void isValid_numericString_fails() {
    TestRecord record = new TestRecord("12345");

    Set<ConstraintViolation<TestRecord>> violations = validator.validate(record);

    assertThat(violations).hasSize(1);
  }

  record TestRecord(@DocumentReference String documentRef) {}
}

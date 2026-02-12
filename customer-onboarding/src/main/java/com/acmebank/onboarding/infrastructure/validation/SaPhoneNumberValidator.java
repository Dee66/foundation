package com.acmebank.onboarding.infrastructure.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Validates SA phone number format. Currently basic format check only. */
public class SaPhoneNumberValidator
    implements ConstraintValidator<SaPhoneNumber, String> {

  private static final String PHONE_NUMBER_PATTERN = "^(\\+27|0)[0-9]{9,12}$";

  @Override
  public void initialize(SaPhoneNumber constraintAnnotation) {}

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null || value.isBlank()) {
      return true;
    }
    String normalized = value.replaceAll("\\s", "");
    return normalized.matches(PHONE_NUMBER_PATTERN);
  }
}

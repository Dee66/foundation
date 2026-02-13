package com.acmebank.onboarding.infrastructure.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

/** Validates SA phone number format: +27 or 0 prefix followed by exactly 9 digits. */
public class SaPhoneNumberValidator implements ConstraintValidator<SaPhoneNumber, String> {

  private static final Pattern PHONE_NUMBER_PATTERN = Pattern.compile("^(\\+27|0)[0-9]{9}$");

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null || value.isBlank()) {
      return true;
    }
    String normalized = value.replaceAll("\\s", "");
    return PHONE_NUMBER_PATTERN.matcher(normalized).matches();
  }
}

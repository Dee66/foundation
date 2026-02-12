package com.acmebank.onboarding.infrastructure.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validates SA ID number format and Luhn check digit.
 *
 * <p>SA ID numbers are 13 digits (YYMMDDSSSSCA) where the last digit is a Luhn mod-10 check digit.
 * This validator checks:
 *
 * <ul>
 *   <li>Exactly 13 digits
 *   <li>Valid Luhn check digit
 * </ul>
 *
 * <p>Date range and citizenship validation are deferred to Day 1 (business rules).
 */
public class SaIdNumberValidator implements ConstraintValidator<SaIdNumber, String> {

  private static final java.util.regex.Pattern ID_NUMBER_PATTERN =
      java.util.regex.Pattern.compile("^[0-9]{13}$");

  @Override
  public void initialize(SaIdNumber constraintAnnotation) {}

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null || value.isBlank()) {
      return true;
    }
    return ID_NUMBER_PATTERN.matcher(value).matches() && isValidLuhn(value);
  }

  private static boolean isValidLuhn(String number) {
    int sum = 0;
    boolean doubleDigit = false;
    for (int i = number.length() - 1; i >= 0; i--) {
      int digit = number.charAt(i) - '0';
      if (doubleDigit) {
        digit *= 2;
        if (digit > 9) {
          digit -= 9;
        }
      }
      sum += digit;
      doubleDigit = !doubleDigit;
    }
    return sum % 10 == 0;
  }
}

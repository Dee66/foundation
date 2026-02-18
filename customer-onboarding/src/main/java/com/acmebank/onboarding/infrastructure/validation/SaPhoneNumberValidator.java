package com.acmebank.onboarding.infrastructure.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

/**
 * Validates SA phone number format.
 *
 * <p>Accepted formats:
 *
 * <ul>
 *   <li>{@code +27} followed by 9 digits where the first digit is 6, 7, or 8 (mobile) or 1-5
 *       (landline): e.g. {@code +27821234567}
 *   <li>{@code 0} followed by the same 9-digit subscriber number: e.g. {@code 0821234567}
 * </ul>
 *
 * <p>This validates format only; area code validity (e.g. 083 vs 089) is not checked. Numbers
 * starting with {@code 00} (international dialling prefix) are explicitly rejected.
 *
 * <p>Null and blank values are considered valid (use {@code @NotBlank} to enforce presence).
 */
public class SaPhoneNumberValidator implements ConstraintValidator<SaPhoneNumber, String> {

  // First subscriber digit must be 1-9: rejects 00x numbers (international prefix, not valid SA).
  private static final Pattern PHONE_NUMBER_PATTERN =
      Pattern.compile("^(\\+27|0)[1-9][0-9]{8}$");

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null || value.isBlank()) {
      return true;
    }
    String normalized = value.replaceAll("\\s", "");
    return PHONE_NUMBER_PATTERN.matcher(normalized).matches();
  }
}

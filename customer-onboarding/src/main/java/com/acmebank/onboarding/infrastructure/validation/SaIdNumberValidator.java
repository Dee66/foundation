package com.acmebank.onboarding.infrastructure.validation;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validates South African ID number format per Department of Home Affairs specification.
 *
 * <p>Format: {@code YYMMDD GSSS C A Z} (13 digits) where:
 *
 * <ul>
 *   <li>{@code YYMMDD} - date of birth; validated as a real calendar date using a dynamic century
 *       pivot: YY &le; current 2-digit year → 20xx, YY > current 2-digit year → 19xx. The pivot
 *       is evaluated at validation time so IDs for people born in the current year are always
 *       resolved correctly without code changes.
 *   <li>{@code GSSS} - gender/sequence (0000-4999 female, 5000-9999 male)
 *   <li>{@code C} - citizenship (0 = SA citizen, 1 = permanent resident)
 *   <li>{@code A} - formerly race, now 8 or 9
 *   <li>{@code Z} - Luhn mod-10 check digit
 * </ul>
 *
 * <p>Null and blank values are considered valid (use {@code @NotBlank} to enforce presence).
 * Leading/trailing whitespace is stripped; embedded whitespace is rejected.
 */
public class SaIdNumberValidator implements ConstraintValidator<SaIdNumber, String> {

  // Only 13 consecutive digits — no embedded spaces (those would pass after strip).
  private static final Pattern THIRTEEN_DIGITS = Pattern.compile("^[0-9]{13}$");

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null || value.isBlank()) {
      return true;
    }
    // Strip only leading/trailing whitespace; embedded spaces indicate an invalid format.
    String id = value.strip();
    return THIRTEEN_DIGITS.matcher(id).matches()
        && hasValidDate(id)
        && hasValidCitizenship(id)
        && hasValidLuhn(id);
  }

  /**
   * Validates that digits 0-5 form a real calendar date.
   *
   * <p>Uses {@link LocalDate#of} for strict validation: Feb 29 is only accepted if the resolved
   * year is a leap year; Apr 31, Jun 31, etc. are always rejected.
   *
   * <p>Century pivot is dynamic: evaluated against the current year at validation time, so a
   * person born in any year up to and including the current year is resolved to the 2000s;
   * earlier two-digit years are resolved to the 1900s. Example at runtime in 2026: YY 00-26 →
   * 2000-2026, YY 27-99 → 1927-1999.
   */
  private static boolean hasValidDate(String id) {
    int yy = Integer.parseInt(id.substring(0, 2));
    int month = Integer.parseInt(id.substring(2, 4));
    int day = Integer.parseInt(id.substring(4, 6));
    int currentYY = LocalDate.now().getYear() % 100;
    int year = yy <= currentYY ? 2000 + yy : 1900 + yy;
    try {
      LocalDate.of(year, month, day);
      return true;
    } catch (DateTimeException e) {
      return false;
    }
  }

  /** Citizenship digit (position 10) must be 0 (SA citizen) or 1 (permanent resident). */
  private static boolean hasValidCitizenship(String id) {
    int citizenship = id.charAt(10) - '0';
    return citizenship == 0 || citizenship == 1;
  }

  /** Luhn mod-10 checksum over all 13 digits. */
  private static boolean hasValidLuhn(String number) {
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

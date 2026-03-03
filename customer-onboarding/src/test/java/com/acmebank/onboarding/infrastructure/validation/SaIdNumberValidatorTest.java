package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("SaIdNumberValidator")
class SaIdNumberValidatorTest {

  private Validator validator;

  @BeforeEach
  void setUp() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @Nested
  @DisplayName("Null and blank handling")
  class NullAndBlankTests {

    @Test
    void isValid_null_passes() {
      assertThat(validate(null)).isEmpty();
    }

    @Test
    void isValid_blank_passes() {
      assertThat(validate("   ")).isEmpty();
    }

    @Test
    void isValid_empty_passes() {
      assertThat(validate("")).isEmpty();
    }
  }

  @Nested
  @DisplayName("Format validation (length, digits)")
  class FormatTests {

    @Test
    void isValid_valid13DigitId_passes() {
      assertThat(validate("8001015009087")).isEmpty();
    }

    @Test
    void isValid_containsLetters_fails() {
      assertViolation("800101500908A");
    }

    @Test
    void isValid_tooShort_fails() {
      assertViolation("123456789012");
    }

    @Test
    void isValid_tooLong_fails() {
      assertViolation("12345678901234");
    }

    @Test
    void isValid_specialCharacters_fails() {
      assertViolation("8001015009-87");
    }
  }

  @Nested
  @DisplayName("Date of birth validation (YYMMDD)")
  class DateValidationTests {

    @ParameterizedTest(name = "month {0} is invalid")
    @ValueSource(strings = {"8000015009087", "8013015009087"})
    void isValid_invalidMonth_fails(String id) {
      assertViolation(id);
    }

    @Test
    void isValid_dayZero_fails() {
      assertViolation("8001005009087");
    }

    @Test
    void isValid_day32_fails() {
      assertViolation("8001325009087");
    }

    @Test
    void isValid_feb30_fails() {
      // February has max 29 days
      assertViolation("8002305009087");
    }

    @Test
    void isValid_apr31_fails() {
      // April has 30 days
      assertViolation("8004315009087");
    }

    @Test
    void isValid_jun31_fails() {
      // June has 30 days
      assertViolation("8006315009087");
    }

    @Test
    void isValid_feb29LeapYear_passes() {
      // 80 > currentYY (≈26) → 1900 + 80 = 1980 (leap year): Feb 29 is valid
      assertThat(validate("8002295009086")).isEmpty();
    }

    @Test
    void isValid_feb29NonLeapYear_fails() {
      // 99 > currentYY (≈26) → 1900 + 99 = 1999 (not a leap year): Feb 29 is invalid
      // (Luhn is irrelevant; date check fires first)
      assertViolation("9902295009086");
    }

    @Test
    void isValid_feb29Year2000LeapYear_passes() {
      // 00 <= currentYY (≈26) → 2000 + 0 = 2000 (leap year): Feb 29 is valid
      assertThat(validate("0002295009084")).isEmpty();
    }

    @Test
    void isValid_yearWithDynamicPivot_passes() {
      // YY=25: 25 <= currentYY (≈26) → 2025 (valid year); Jan 15 2025 is a real date.
      // This test would have FAILED with the old hardcoded pivot (25 > 24 → 1925),
      // because valid IDs for people born in 2025 are being issued right now.
      assertThat(validate("2501155009082")).isEmpty();
    }

    @Test
    void isValid_jan31_passes() {
      // January has 31 days
      assertThat(validate("8001315009084")).isEmpty();
    }
  }

  @Nested
  @DisplayName("Citizenship digit validation (position 10)")
  class CitizenshipTests {

    @Test
    void isValid_saCitizen_passes() {
      // Position 10 = 0 (SA citizen): 8001015009087
      assertThat(validate("8001015009087")).isEmpty();
    }

    @Test
    void isValid_permanentResident_passes() {
      // Position 10 = 1 (permanent resident): 8001015009187
      assertThat(validate("8001015009186")).isEmpty();
    }

    @ParameterizedTest(name = "citizenship digit {0} is invalid")
    @ValueSource(
        strings = {
          "8001015009287", // citizenship = 2
          "8001015009587", // citizenship = 5
          "8001015009987" // citizenship = 9
        })
    void isValid_invalidCitizenshipDigit_fails(String id) {
      assertViolation(id);
    }
  }

  @Nested
  @DisplayName("Luhn check digit")
  class LuhnTests {

    @Test
    void isValid_validLuhnCheckDigit_passes() {
      assertThat(validate("8001015009087")).isEmpty();
    }

    @Test
    void isValid_invalidLuhnCheckDigit_fails() {
      // Same as valid ID but last digit changed (6 instead of 7)
      assertViolation("8001015009086");
    }
  }

  @Nested
  @DisplayName("Whitespace handling")
  class WhitespaceTests {

    @Test
    void isValid_leadingTrailingWhitespace_strippedAndPasses() {
      // Leading/trailing whitespace is stripped; the 13 digits are valid
      assertThat(validate("  8001015009087  ")).isEmpty();
    }

    @Test
    void isValid_embeddedSpaces_fails() {
      // Embedded spaces are NOT stripped — "800 1015009 087" has embedded spaces
      // and is an invalid format (not 13 consecutive digits)
      assertViolation("8001 0150 09087");
    }

    @Test
    void isValid_leadingTrailingSpacesWithInvalidLuhn_fails() {
      assertViolation("  8001015009086  ");
    }
  }

  @Nested
  @DisplayName("Error message")
  class ErrorMessageTests {

    @Test
    void isValid_invalidId_returnsExpectedMessage() {
      Set<ConstraintViolation<TestRecord>> violations = validate("0000000000000");
      assertThat(violations).hasSize(1);
      assertThat(violations.iterator().next().getMessage())
          .contains("Invalid South African ID number format");
    }
  }

  private Set<ConstraintViolation<TestRecord>> validate(String idNumber) {
    return validator.validate(new TestRecord(idNumber));
  }

  private void assertViolation(String idNumber) {
    assertThat(validate(idNumber)).isNotEmpty();
  }

  record TestRecord(@SaIdNumber String idNumber) {}
}

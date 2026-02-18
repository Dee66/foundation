package com.acmebank.onboarding.infrastructure.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("PiiMaskingConverter")
class PiiMaskingConverterTest {

  @Nested
  @DisplayName("convert()")
  class ConvertTests {

    @Test
    @DisplayName("delegates to maskPii for normal messages")
    void convert_normalMessage_masksPii() {
      PiiMaskingConverter converter = new PiiMaskingConverter();
      ILoggingEvent event = mock(ILoggingEvent.class);
      when(event.getFormattedMessage()).thenReturn("User 9501015800081 logged in");

      String result = converter.convert(event);

      assertThat(result).isEqualTo("User 950101******* logged in");
    }

    @Test
    @DisplayName("returns empty string for null message")
    void convert_nullMessage_returnsEmpty() {
      PiiMaskingConverter converter = new PiiMaskingConverter();
      ILoggingEvent event = mock(ILoggingEvent.class);
      when(event.getFormattedMessage()).thenReturn(null);

      String result = converter.convert(event);

      assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("returns message unchanged when no PII present")
    void convert_noPii_returnsOriginal() {
      PiiMaskingConverter converter = new PiiMaskingConverter();
      ILoggingEvent event = mock(ILoggingEvent.class);
      when(event.getFormattedMessage()).thenReturn("Application started successfully");

      String result = converter.convert(event);

      assertThat(result).isEqualTo("Application started successfully");
    }
  }

  @Nested
  @DisplayName("SA ID Number Masking")
  class SaIdNumberTests {

    @Test
    @DisplayName("masks 13-digit SA ID number preserving date of birth prefix")
    void maskPii_saIdNumber_masksLast7Digits() {
      String input = "User ID: 9501015800081 submitted application";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("User ID: 950101******* submitted application");
    }

    @Test
    @DisplayName("masks multiple SA ID numbers in same message")
    void maskPii_multipleSaIds_masksAll() {
      String input = "Comparing 9501015800081 with 8812125009087";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result)
          .contains("950101*******")
          .contains("881212*******")
          .doesNotContain("9501015800081")
          .doesNotContain("8812125009087");
    }

    @Test
    @DisplayName("does not mask numbers that are not valid SA ID format")
    void maskPii_invalidIdFormat_noMasking() {
      String input = "Reference: 1234567890123";
      String result = PiiMaskingConverter.maskPii(input);
      // 12 is not a valid month, so this shouldn't match the SA ID pattern
      assertThat(result).isEqualTo("Reference: 1234567890123");
    }

    @Test
    @DisplayName("does not mask shorter numeric sequences")
    void maskPii_shortNumber_noMasking() {
      String input = "Error code: 12345";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("Error code: 12345");
    }

    @Test
    @DisplayName("masks SA ID preceded by underscore (non-digit non-space boundary)")
    void maskPii_saIdAfterUnderscore_masks() {
      // (?<!\\d) only blocks when the preceding character IS a digit.
      // An underscore is NOT a digit, so the SA ID preceded by '_' is correctly masked.
      // The old \\b approach would have failed here because '_' is a word character,
      // and \\b does not fire between two word characters (e.g. '_' and '9').
      String input = "id_9501015800081_end";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("id_950101*******_end");
    }

    @Test
    @DisplayName("does not mask 13-digit SA ID prefix when followed immediately by another digit")
    void maskPii_14DigitAllDigits_noSaIdMasking() {
      // (?!\\d) blocks the SA ID match when the 14th character is a digit.
      // "9911115009087" is a valid 13-digit SA ID; appending "4" makes it 14 digits.
      // The lookahead sees '4' at position 13, preventing the false-positive match.
      // The number starts with '9' so no position within it triggers SA phone masking.
      String input = "code 99111150090874 end";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("code 99111150090874 end");
    }
  }

  @Nested
  @DisplayName("Email Masking")
  class EmailTests {

    @Test
    @DisplayName("masks email preserving first character and domain")
    void maskPii_email_masksLocalPart() {
      String input = "Contact: john.doe@acmebank.co.za for details";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("Contact: j***@acmebank.co.za for details");
    }

    @Test
    @DisplayName("masks email with simple local part")
    void maskPii_simpleEmail_masksLocalPart() {
      String input = "Sent to user@example.com";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("Sent to u***@example.com");
    }

    @Test
    @DisplayName("masks multiple emails in the same message")
    void maskPii_multipleEmails_masksAll() {
      String input = "From alice@test.com to bob@test.com";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result)
          .contains("a***@test.com")
          .contains("b***@test.com")
          .doesNotContain("alice")
          .doesNotContain("bob@");
    }

    @Test
    @DisplayName("does not mask non-email text containing @")
    void maskPii_atSymbolInText_noMasking() {
      String input = "Annotation @Override processed";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("Annotation @Override processed");
    }
  }

  @Nested
  @DisplayName("Phone Number Masking")
  class PhoneNumberTests {

    @Test
    @DisplayName("masks +27 prefixed phone number preserving first 2 and last 2 digits")
    void maskPii_internationalPhone_masks() {
      String input = "Calling +27821234567";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("Calling +2782*****67");
    }

    @Test
    @DisplayName("masks 0-prefixed phone number preserving local prefix")
    void maskPii_localPhone_masks() {
      String input = "SMS sent to 0821234567";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo("SMS sent to 082*****67");
    }

    @Test
    @DisplayName("masks multiple phone numbers preserving original prefixes")
    void maskPii_multiplePhones_masksAll() {
      String input = "Primary: +27821234567, Secondary: 0731234567";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).doesNotContain("1234567").contains("+2782*****67").contains("073*****67");
    }
  }

  @Nested
  @DisplayName("Mixed PII")
  class MixedPiiTests {

    @Test
    @DisplayName("masks all PII types in a single log message")
    void maskPii_allTypes_masksEverything() {
      String input = "User 9501015800081 email john@test.com phone +27821234567";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result)
          .doesNotContain("9501015800081")
          .doesNotContain("john@")
          .doesNotContain("+27821234567")
          .contains("950101*******")
          .contains("j***@test.com")
          .contains("+2782*****67");
    }

    @Test
    @DisplayName("returns empty string for null message")
    void maskPii_emptyString_returnsEmpty() {
      assertThat(PiiMaskingConverter.maskPii("")).isEmpty();
    }

    @Test
    @DisplayName("returns message as-is when no PII present")
    void maskPii_noPii_returnsOriginal() {
      String input = "Application status changed to PENDING_REVIEW";
      String result = PiiMaskingConverter.maskPii(input);
      assertThat(result).isEqualTo(input);
    }
  }
}

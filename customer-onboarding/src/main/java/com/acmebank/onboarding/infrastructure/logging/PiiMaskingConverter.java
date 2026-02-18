package com.acmebank.onboarding.infrastructure.logging;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Logback converter that masks PII in log messages.
 *
 * <p>Detects and masks SA ID numbers (13 digits), email addresses, and SA phone numbers before they
 * reach log output. Defence-in-depth; developers should still avoid logging PII.
 */
public class PiiMaskingConverter extends ClassicConverter {

  // SA ID: exactly 13-digit number starting with YYMMDD. Negative lookahead (?!\d) and
  // lookbehind (?<!\d) prevent matching the first 13 digits of a longer numeric string
  // (e.g. a 14-digit bank account number that happens to start with a valid YYMMDD prefix).
  private static final Pattern SA_ID_PATTERN =
      Pattern.compile("(?<!\\d)(\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01]))\\d{7}(?!\\d)");

  // Email: captures first char and domain for partial masking.
  private static final Pattern EMAIL_PATTERN =
      Pattern.compile("\\b([A-Za-z0-9])[A-Za-z0-9._%+-]*@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})\\b");

  // SA phone: +27/0 prefix. Captures prefix, first 2 digits, and last 2 for partial masking.
  private static final Pattern SA_PHONE_PATTERN =
      Pattern.compile("(\\+27|0)(\\d{2})\\d{5,6}(\\d{2})\\b");

  @Override
  public String convert(ILoggingEvent event) {
    String message = event.getFormattedMessage();
    if (message == null) {
      return "";
    }
    return maskPii(message);
  }

  /** Applies all PII masking patterns to the given text. */
  public static String maskPii(String text) {
    String result = applyMask(text, SA_ID_PATTERN, m -> m.group(1) + "*******");
    result = applyMask(result, EMAIL_PATTERN, m -> m.group(1) + "***@" + m.group(2));
    return applyMask(result, SA_PHONE_PATTERN, m -> m.group(1) + m.group(2) + "*****" + m.group(3));
  }

  private static String applyMask(
      String text, Pattern pattern, Function<Matcher, String> replacer) {
    Matcher matcher = pattern.matcher(text);
    StringBuilder sb = new StringBuilder();
    while (matcher.find()) {
      matcher.appendReplacement(sb, Matcher.quoteReplacement(replacer.apply(matcher)));
    }
    matcher.appendTail(sb);
    return sb.toString();
  }
}

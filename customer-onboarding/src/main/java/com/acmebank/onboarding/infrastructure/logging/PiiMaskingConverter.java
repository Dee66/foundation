package com.acmebank.onboarding.infrastructure.logging;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;

/**
 * Logback converter that masks PII in log messages.
 *
 * Detects and masks SA ID numbers (13 digits), email addresses, and SA phone numbers
 * before they reach log output. Defence-in-depth — developers should still avoid logging PII.
 */
public class PiiMaskingConverter extends ClassicConverter {

    // SA ID: 13-digit number starting with YYMMDD. Captures first 6 digits for partial masking.
    private static final Pattern SA_ID_PATTERN =
            Pattern.compile("\\b(\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01]))\\d{7}\\b");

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
        String result = maskSaIdNumbers(text);
        result = maskEmails(result);
        result = maskPhoneNumbers(result);
        return result;
    }

    private static String maskSaIdNumbers(String text) {
        Matcher matcher = SA_ID_PATTERN.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(sb, matcher.group(1) + "*******");
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String maskEmails(String text) {
        Matcher matcher = EMAIL_PATTERN.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(sb, matcher.group(1) + "***@" + matcher.group(2));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String maskPhoneNumbers(String text) {
        Matcher matcher = SA_PHONE_PATTERN.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(sb,
                    matcher.group(1) + matcher.group(2) + "*****" + matcher.group(3));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}

package com.acmebank.onboarding.application.port.out;

import java.util.Map;

/**
 * Customer notification channel (email and SMS).
 *
 * <p>Template-based: callers pass a template name and variables; rendering is handled separately.
 * The mock adapter logs sent notifications for testing.
 */
public interface NotificationService {

  /**
   * Sends an email notification.
   *
   * @param notification the notification details
   */
  void sendEmail(Notification notification);

  /**
   * Sends an SMS notification.
   *
   * @param notification the notification details
   */
  void sendSms(Notification notification);

  /**
   * Notification value object. Covers both email and SMS.
   *
   * @param recipient email address or phone number
   * @param subject email subject (ignored for SMS)
   * @param templateName template identifier (e.g., "welcome-email", "otp-sms")
   * @param templateVariables key-value pairs for template placeholders
   * @param body pre-rendered body (alternative to template; used if templateName is null)
   */
  record Notification(
      String recipient,
      String subject,
      String templateName,
      Map<String, String> templateVariables,
      String body) {
    /** Compact constructor — defensive copy prevents external mutation of template variables. */
    public Notification {
      templateVariables =
          templateVariables != null ? Map.copyOf(templateVariables) : Map.of();
    }

    /** Simple notification with pre-rendered body (no template). */
    public static Notification simple(String recipient, String subject, String body) {
      return new Notification(recipient, subject, null, Map.of(), body);
    }

    /** Template-based notification. */
    public static Notification fromTemplate(
        String recipient, String subject, String templateName, Map<String, String> variables) {
      return new Notification(recipient, subject, templateName, Map.copyOf(variables), null);
    }
  }
}

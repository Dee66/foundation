package com.acmebank.onboarding.application.port.out;

import java.util.Map;

/**
 * Outbound port for sending notifications to customers.
 *
 * <p>Supports email and SMS channels. Uses a template-based approach
 * so that notification content is decoupled from sending logic.
 * Template rendering is the caller's responsibility (or a template
 * engine injected separately).</p>
 *
 * <p>Implementations may use AWS SES, SNS, or third-party providers.
 * The mock adapter logs and stores sent notifications for testing.</p>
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
     * @param recipient        email address or phone number
     * @param subject          email subject (ignored for SMS)
     * @param templateName     template identifier (e.g., "welcome-email", "otp-sms")
     * @param templateVariables key-value pairs for template placeholders
     * @param body             pre-rendered body (alternative to template; used if templateName is null)
     */
    record Notification(
            String recipient,
            String subject,
            String templateName,
            Map<String, String> templateVariables,
            String body
    ) {
        /** Simple notification with pre-rendered body (no template). */
        public static Notification simple(String recipient, String subject, String body) {
            return new Notification(recipient, subject, null, Map.of(), body);
        }

        /** Template-based notification. */
        public static Notification fromTemplate(String recipient, String subject,
                                                  String templateName, Map<String, String> variables) {
            return new Notification(recipient, subject, templateName, Map.copyOf(variables), null);
        }
    }
}

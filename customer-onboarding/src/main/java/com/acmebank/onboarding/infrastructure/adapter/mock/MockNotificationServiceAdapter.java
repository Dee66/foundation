package com.acmebank.onboarding.infrastructure.adapter.mock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.acmebank.onboarding.application.port.out.NotificationService;

/**
 * Dev-profile stub for {@link NotificationService}. Logs email/SMS to console instead of sending.
 * Keeps an in-memory list for integration test assertions.
 */
@Component
@Profile("dev")
public class MockNotificationServiceAdapter implements NotificationService {

  private static final Logger log = LoggerFactory.getLogger(MockNotificationServiceAdapter.class);

  private final List<SentMessage> sentMessages = Collections.synchronizedList(new ArrayList<>());

  @Override
  public void sendEmail(final Notification notification) {
    log.info(
        "MOCK: sendEmail - to={}, subject={}, template={}",
        notification.recipient(),
        notification.subject(),
        notification.templateName());
    sentMessages.add(
        new SentMessage(
            MessageType.EMAIL,
            notification.recipient(),
            notification.subject(),
            notification.body()));
  }

  @Override
  public void sendSms(final Notification notification) {
    String body = notification.body();
    log.info(
        "MOCK: sendSms - to={}, template={}, body length={}",
        notification.recipient(),
        notification.templateName(),
        body != null ? body.length() : 0);
    sentMessages.add(new SentMessage(MessageType.SMS, notification.recipient(), null, body));
  }

  List<SentMessage> getSentMessages() {
    return Collections.unmodifiableList(sentMessages);
  }

  int size() {
    return sentMessages.size();
  }

  void clear() {
    sentMessages.clear();
  }

  /** Type of notification sent. */
  enum MessageType {
    EMAIL,
    SMS
  }

  /**
   * Record of a message sent through the mock.
   *
   * @param type email or SMS
   * @param recipient email address or phone number
   * @param subject email subject (null for SMS)
   * @param body message body
   */
  record SentMessage(MessageType type, String recipient, String subject, String body) {}
}

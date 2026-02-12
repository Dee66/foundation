package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.application.port.out.NotificationService.Notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

/**
 * Tests for {@link MockNotificationServiceAdapter}.
 */
@DisplayName("MockNotificationServiceAdapter")
class MockNotificationServiceAdapterTest {

    private MockNotificationServiceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new MockNotificationServiceAdapter();
    }

    @Test
    @DisplayName("sendEmail records the message")
    void sendEmail_recordsMessage() {
        adapter.sendEmail(Notification.simple("user@example.com", "Welcome", "Hello there"));

        assertThat(adapter.getSentMessages()).hasSize(1);
        assertThat(adapter.getSentMessages().getFirst().type())
                .isEqualTo(MockNotificationServiceAdapter.MessageType.EMAIL);
        assertThat(adapter.getSentMessages().getFirst().recipient())
                .isEqualTo("user@example.com");
        assertThat(adapter.getSentMessages().getFirst().subject())
                .isEqualTo("Welcome");
    }

    @Test
    @DisplayName("sendEmail with template records correctly")
    void sendEmail_withTemplate_recordsMessage() {
        adapter.sendEmail(Notification.fromTemplate(
                "user@example.com", "Welcome", "welcome-email",
                Map.of("name", "John")));

        assertThat(adapter.getSentMessages()).hasSize(1);
        assertThat(adapter.getSentMessages().getFirst().recipient())
                .isEqualTo("user@example.com");
    }

    @Test
    @DisplayName("sendSms records the message")
    void sendSms_recordsMessage() {
        adapter.sendSms(Notification.simple("+27821234567", null, "Your OTP is 123456"));

        assertThat(adapter.getSentMessages()).hasSize(1);
        assertThat(adapter.getSentMessages().getFirst().type())
                .isEqualTo(MockNotificationServiceAdapter.MessageType.SMS);
        assertThat(adapter.getSentMessages().getFirst().recipient())
                .isEqualTo("+27821234567");
        assertThat(adapter.getSentMessages().getFirst().body())
                .contains("123456");
    }

    @Test
    @DisplayName("multiple sends accumulate messages")
    void multipleSends_accumulateMessages() {
        adapter.sendEmail(Notification.simple("a@b.com", "Test1", "Body1"));
        adapter.sendSms(Notification.simple("+27820000000", null, "OTP"));
        adapter.sendEmail(Notification.simple("c@d.com", "Test2", "Body2"));

        assertThat(adapter.getSentMessages()).hasSize(3);
    }

    @Test
    @DisplayName("clearSentMessages empties the list")
    void clearSentMessages_emptiesList() {
        adapter.sendEmail(Notification.simple("a@b.com", "Test", "Body"));
        adapter.clearSentMessages();

        assertThat(adapter.getSentMessages()).isEmpty();
    }
}

package com.acmebank.onboarding.application.port.out;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("NotificationService")
class NotificationServiceTest {

  @Nested
  @DisplayName("Notification")
  class NotificationTest {

    @Nested
    @DisplayName("simple factory method")
    class SimpleTests {

      @Test
      @DisplayName("creates notification with pre-rendered body")
      void simple_validArgs_createsNotification() {
        var notification =
            NotificationService.Notification.simple(
                "user@example.com", "Welcome", "Hello, welcome!");

        assertThat(notification.recipient()).isEqualTo("user@example.com");
        assertThat(notification.subject()).isEqualTo("Welcome");
        assertThat(notification.body()).isEqualTo("Hello, welcome!");
      }

      @Test
      @DisplayName("sets templateName to null")
      void simple_validArgs_templateNameIsNull() {
        var notification =
            NotificationService.Notification.simple("user@example.com", "Subject", "Body");

        assertThat(notification.templateName()).isNull();
      }

      @Test
      @DisplayName("sets templateVariables to empty map")
      void simple_validArgs_templateVariablesEmpty() {
        var notification =
            NotificationService.Notification.simple("user@example.com", "Subject", "Body");

        assertThat(notification.templateVariables()).isEmpty();
      }
    }

    @Nested
    @DisplayName("fromTemplate factory method")
    class FromTemplateTests {

      @Test
      @DisplayName("creates notification with template name and variables")
      void fromTemplate_validArgs_createsNotification() {
        var variables = Map.of("name", "John", "otp", "123456");
        var notification =
            NotificationService.Notification.fromTemplate(
                "+27821234567", "OTP Code", "otp-sms", variables);

        assertThat(notification.recipient()).isEqualTo("+27821234567");
        assertThat(notification.subject()).isEqualTo("OTP Code");
        assertThat(notification.templateName()).isEqualTo("otp-sms");
        assertThat(notification.templateVariables()).containsEntry("name", "John");
        assertThat(notification.templateVariables()).containsEntry("otp", "123456");
      }

      @Test
      @DisplayName("sets body to null")
      void fromTemplate_validArgs_bodyIsNull() {
        var notification =
            NotificationService.Notification.fromTemplate(
                "user@example.com", "Welcome", "welcome-email", Map.of("name", "Jane"));

        assertThat(notification.body()).isNull();
      }

      @Test
      @DisplayName("creates defensive copy of template variables")
      void fromTemplate_mutableMap_createsDefensiveCopy() {
        var variables = new java.util.HashMap<String, String>();
        variables.put("key", "value");

        var notification =
            NotificationService.Notification.fromTemplate(
                "user@example.com", "Test", "template", variables);

        variables.put("extra", "should-not-appear");

        assertThat(notification.templateVariables()).doesNotContainKey("extra");
      }
    }

    @Nested
    @DisplayName("Record semantics")
    class RecordSemanticsTests {

      @Test
      @DisplayName("equality_sameFields_areEqual")
      void equality_sameFields_areEqual() {
        var a = NotificationService.Notification.simple("user@example.com", "Subject", "Body");
        var b = NotificationService.Notification.simple("user@example.com", "Subject", "Body");

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
      }

      @Test
      @DisplayName("equality_differentFields_areNotEqual")
      void equality_differentFields_areNotEqual() {
        var a = NotificationService.Notification.simple("a@example.com", "Subject", "Body");
        var b = NotificationService.Notification.simple("b@example.com", "Subject", "Body");

        assertThat(a).isNotEqualTo(b);
      }
    }
  }
}

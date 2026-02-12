package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;

import com.acmebank.onboarding.application.port.in.FileValidator.ValidationResult;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ContentTypeValidator")
class ContentTypeValidatorTest {

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("rejects null allowed types")
        void constructor_null_throws() {
            assertThatThrownBy(() -> new ContentTypeValidator(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("rejects empty allowed types")
        void constructor_empty_throws() {
            assertThatThrownBy(() -> new ContentTypeValidator(Set.of()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("validate()")
    class ValidateTests {

        private final ContentTypeValidator validator =
                new ContentTypeValidator(Set.of("application/pdf", "image/jpeg"));

        @Test
        @DisplayName("accepts allowed content type")
        void validate_allowedType_ok() {
            ValidationResult result = validator.validate(
                    new byte[10], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("rejects disallowed content type")
        void validate_disallowedType_rejected() {
            ValidationResult result = validator.validate(
                    new byte[10], "doc.exe", "application/octet-stream");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("CONTENT_TYPE_NOT_ALLOWED");
        }

        @Test
        @DisplayName("rejects null content type")
        void validate_nullContentType_rejected() {
            ValidationResult result = validator.validate(
                    new byte[10], "doc.pdf", null);

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("CONTENT_TYPE_MISSING");
        }

        @Test
        @DisplayName("rejects blank content type")
        void validate_blankContentType_rejected() {
            ValidationResult result = validator.validate(
                    new byte[10], "doc.pdf", "  ");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("CONTENT_TYPE_MISSING");
        }

        @Test
        @DisplayName("normalizes case for comparison")
        void validate_upperCaseType_ok() {
            ValidationResult result = validator.validate(
                    new byte[10], "doc.pdf", "Application/PDF");

            assertThat(result.valid()).isTrue();
        }
    }
}

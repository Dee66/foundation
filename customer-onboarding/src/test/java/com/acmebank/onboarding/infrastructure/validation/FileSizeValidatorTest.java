package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.acmebank.onboarding.application.port.in.FileValidator;
import com.acmebank.onboarding.application.port.in.FileValidator.ValidationResult;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("FileSizeValidator")
class FileSizeValidatorTest {

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("rejects zero max size")
        void constructor_zeroMax_throws() {
            assertThatThrownBy(() -> new FileSizeValidator(0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("positive");
        }

        @Test
        @DisplayName("rejects negative max size")
        void constructor_negativeMax_throws() {
            assertThatThrownBy(() -> new FileSizeValidator(-1))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("validate()")
    class ValidateTests {

        private final FileValidator validator = new FileSizeValidator(1024);

        @Test
        @DisplayName("accepts file within limit")
        void validate_withinLimit_ok() {
            ValidationResult result = validator.validate(
                    new byte[512], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isTrue();
            assertThat(result.code()).isNull();
        }

        @Test
        @DisplayName("accepts file at exact limit")
        void validate_atLimit_ok() {
            ValidationResult result = validator.validate(
                    new byte[1024], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("rejects file over limit")
        void validate_overLimit_rejected() {
            ValidationResult result = validator.validate(
                    new byte[1025], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("FILE_TOO_LARGE");
        }

        @Test
        @DisplayName("rejects null data")
        void validate_nullData_rejected() {
            ValidationResult result = validator.validate(
                    null, "doc.pdf", "application/pdf");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("FILE_EMPTY");
        }

        @Test
        @DisplayName("rejects empty data")
        void validate_emptyData_rejected() {
            ValidationResult result = validator.validate(
                    new byte[0], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("FILE_EMPTY");
        }
    }
}

package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;

import com.acmebank.onboarding.application.port.in.FileValidator;
import com.acmebank.onboarding.application.port.in.FileValidator.ValidationResult;
import com.acmebank.onboarding.infrastructure.adapter.mock.MockVirusScannerAdapter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("FileValidationChain")
class FileValidationChainTest {

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("rejects null validators")
        void constructor_null_throws() {
            assertThatThrownBy(() -> new FileValidationChain(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("rejects empty validators")
        void constructor_empty_throws() {
            assertThatThrownBy(() -> new FileValidationChain(List.of()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("validate()")
    class ValidateTests {

        @Test
        @DisplayName("passes when all validators pass")
        void validate_allPass_ok() {
            FileValidationChain chain = new FileValidationChain(List.of(
                    new FileSizeValidator(10_000),
                    new ContentTypeValidator(Set.of("application/pdf")),
                    new VirusScanValidator(new MockVirusScannerAdapter())
            ));

            ValidationResult result = chain.validate(
                    new byte[100], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("fails fast at first failing validator")
        void validate_firstFails_failFast() {
            FileValidationChain chain = new FileValidationChain(List.of(
                    new FileSizeValidator(10),  // will fail — data is 100 bytes
                    new ContentTypeValidator(Set.of("application/pdf"))
            ));

            ValidationResult result = chain.validate(
                    new byte[100], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("FILE_TOO_LARGE");
        }

        @Test
        @DisplayName("fails at second validator when first passes")
        void validate_secondFails_returnsSecondError() {
            FileValidationChain chain = new FileValidationChain(List.of(
                    new FileSizeValidator(10_000),
                    new ContentTypeValidator(Set.of("image/jpeg"))  // will fail — pdf not allowed
            ));

            ValidationResult result = chain.validate(
                    new byte[100], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("CONTENT_TYPE_NOT_ALLOWED");
        }

        @Test
        @DisplayName("virus scan fails for eicar file")
        void validate_virusDetected_rejected() {
            FileValidationChain chain = new FileValidationChain(List.of(
                    new FileSizeValidator(10_000),
                    new ContentTypeValidator(Set.of("text/plain")),
                    new VirusScanValidator(new MockVirusScannerAdapter())
            ));

            ValidationResult result = chain.validate(
                    new byte[100], "eicar_test.txt", "text/plain");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("VIRUS_DETECTED");
        }
    }

    @Nested
    @DisplayName("ValidationResult factory methods")
    class ValidationResultTests {

        @Test
        @DisplayName("ok() creates passing result")
        void ok_createsPassingResult() {
            var result = FileValidator.ValidationResult.ok();

            assertThat(result.valid()).isTrue();
            assertThat(result.reason()).isNull();
            assertThat(result.code()).isNull();
        }

        @Test
        @DisplayName("rejected() creates failing result")
        void rejected_createsFailingResult() {
            var result = FileValidator.ValidationResult.rejected("CODE", "reason");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("CODE");
            assertThat(result.reason()).isEqualTo("reason");
        }
    }
}

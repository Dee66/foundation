package com.acmebank.onboarding.infrastructure.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.acmebank.onboarding.application.port.in.FileValidator.ValidationResult;
import com.acmebank.onboarding.application.port.out.VirusScanner;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("VirusScanValidator")
class VirusScanValidatorTest {

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("rejects null virus scanner")
        void constructor_null_throws() {
            assertThatThrownBy(() -> new VirusScanValidator(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("validate()")
    class ValidateTests {

        @Test
        @DisplayName("returns ok when scan is clean")
        void validate_cleanScan_ok() {
            VirusScanner alwaysClean = (data, fn, ct) -> VirusScanner.ScanResult.clean("test");
            var validator = new VirusScanValidator(alwaysClean);

            ValidationResult result = validator.validate(
                    new byte[10], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isTrue();
        }

        @Test
        @DisplayName("returns rejected when scan finds virus")
        void validate_infectedScan_rejected() {
            VirusScanner alwaysInfected = (data, fn, ct) ->
                    VirusScanner.ScanResult.infected("Trojan.Gen", "test");
            var validator = new VirusScanValidator(alwaysInfected);

            ValidationResult result = validator.validate(
                    new byte[10], "doc.pdf", "application/pdf");

            assertThat(result.valid()).isFalse();
            assertThat(result.code()).isEqualTo("VIRUS_DETECTED");
            assertThat(result.reason()).contains("Trojan.Gen");
        }
    }
}

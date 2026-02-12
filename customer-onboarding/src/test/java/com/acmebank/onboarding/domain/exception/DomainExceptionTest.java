package com.acmebank.onboarding.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Domain Exception Hierarchy")
class DomainExceptionTest {

    @Nested
    @DisplayName("StorageNotFoundException")
    class StorageNotFoundExceptionTests {

        @Test
        @DisplayName("carries storage key and masks it in message")
        void constructor_validKey_masksInMessage() {
            var ex = new StorageNotFoundException("abcdefghijklmnop");

            assertThat(ex.getStorageKey()).isEqualTo("abcdefghijklmnop");
            assertThat(ex.getErrorCode()).isEqualTo("STORAGE_NOT_FOUND");
            assertThat(ex.getMessage()).contains("abcd...mnop");
            assertThat(ex.getMessage()).doesNotContain("abcdefghijklmnop");
        }

        @Test
        @DisplayName("masks short keys with ***")
        void constructor_shortKey_masksCompletely() {
            var ex = new StorageNotFoundException("short");

            assertThat(ex.getMessage()).contains("***");
        }

        @Test
        @DisplayName("wraps cause when provided")
        void constructor_withCause_preservesCause() {
            var cause = new RuntimeException("S3 error");
            var ex = new StorageNotFoundException("key123456789", cause);

            assertThat(ex.getCause()).isEqualTo(cause);
        }
    }

    @Nested
    @DisplayName("StorageQuotaExceededException")
    class StorageQuotaExceededExceptionTests {

        @Test
        @DisplayName("carries size details")
        void constructor_validSizes_carriesSizeInfo() {
            var ex = new StorageQuotaExceededException(15_000_000L, 10_000_000L);

            assertThat(ex.getCurrentSizeBytes()).isEqualTo(15_000_000L);
            assertThat(ex.getMaxSizeBytes()).isEqualTo(10_000_000L);
            assertThat(ex.getErrorCode()).isEqualTo("STORAGE_QUOTA_EXCEEDED");
            assertThat(ex.getMessage()).contains("15000000");
            assertThat(ex.getMessage()).contains("10000000");
        }
    }

    @Nested
    @DisplayName("IntegrationException")
    class IntegrationExceptionTests {

        @Test
        @DisplayName("carries service name and retryable flag")
        void constructor_retryable_carriesServiceInfo() {
            var ex = new IntegrationException("DHA", "Connection timeout", true);

            assertThat(ex.getServiceName()).isEqualTo("DHA");
            assertThat(ex.isRetryable()).isTrue();
            assertThat(ex.getErrorCode()).isEqualTo("INTEGRATION_ERROR");
            assertThat(ex.getMessage()).contains("DHA");
            assertThat(ex.getMessage()).contains("Connection timeout");
        }

        @Test
        @DisplayName("non-retryable integration error")
        void constructor_notRetryable_flagIsFalse() {
            var ex = new IntegrationException("CIF", "Bad request", false);

            assertThat(ex.isRetryable()).isFalse();
        }

        @Test
        @DisplayName("wraps cause when provided")
        void constructor_withCause_preservesCause() {
            var cause = new RuntimeException("socket error");
            var ex = new IntegrationException("DHA", "timeout", true, cause);

            assertThat(ex.getCause()).isEqualTo(cause);
        }
    }

    @Nested
    @DisplayName("EntityNotFoundException")
    class EntityNotFoundExceptionTests {

        @Test
        @DisplayName("carries entity type and identifier")
        void constructor_validArgs_carriesEntityInfo() {
            var ex = new EntityNotFoundException("Application", "uuid-123");

            assertThat(ex.getEntityType()).isEqualTo("Application");
            assertThat(ex.getIdentifier()).isEqualTo("uuid-123");
            assertThat(ex.getErrorCode()).isEqualTo("ENTITY_NOT_FOUND");
            assertThat(ex.getMessage()).contains("Application");
            assertThat(ex.getMessage()).contains("uuid-123");
        }
    }

    @Nested
    @DisplayName("BusinessRuleViolationException")
    class BusinessRuleViolationExceptionTests {

        @Test
        @DisplayName("carries rule name")
        void constructor_validArgs_carriesRuleName() {
            var ex = new BusinessRuleViolationException("MIN_AGE", "Applicant must be at least 18");

            assertThat(ex.getRuleName()).isEqualTo("MIN_AGE");
            assertThat(ex.getErrorCode()).isEqualTo("BUSINESS_RULE_VIOLATION");
            assertThat(ex.getMessage()).isEqualTo("Applicant must be at least 18");
        }
    }
}

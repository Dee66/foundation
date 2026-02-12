package com.acmebank.onboarding.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("DuplicateEntityException")
class DuplicateEntityExceptionTest {

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("stores entity type and identifier")
        void constructor_setsFields() {
            var ex = new DuplicateEntityException("Customer", "ID-123");

            assertThat(ex.getEntityType()).isEqualTo("Customer");
            assertThat(ex.getIdentifier()).isEqualTo("ID-123");
            assertThat(ex.getErrorCode()).isEqualTo("DUPLICATE_ENTITY");
            assertThat(ex.getMessage()).contains("Customer").contains("ID-123");
        }

        @Test
        @DisplayName("extends DomainException")
        void constructor_extendsDomainException() {
            var ex = new DuplicateEntityException("Application", "APP-001");

            assertThat(ex).isInstanceOf(DomainException.class);
            assertThat(ex).isInstanceOf(RuntimeException.class);
        }
    }
}

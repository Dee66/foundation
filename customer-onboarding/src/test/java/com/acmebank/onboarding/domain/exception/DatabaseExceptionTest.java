package com.acmebank.onboarding.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("DatabaseException")
class DatabaseExceptionTest {

    @Nested
    @DisplayName("construction")
    class ConstructionTests {

        @Test
        @DisplayName("stores message, cause, and transient flag")
        void constructor_allArgs_setsFields() {
            var cause = new RuntimeException("connection refused");
            var ex = new DatabaseException("DB down", cause, true);

            assertThat(ex.getMessage()).isEqualTo("DB down");
            assertThat(ex.getCause()).isSameAs(cause);
            assertThat(ex.isTransientFailure()).isTrue();
            assertThat(ex.getErrorCode()).isEqualTo("DATABASE_ERROR");
        }

        @Test
        @DisplayName("defaults to non-transient")
        void constructor_twoArgs_defaultsNonTransient() {
            var cause = new RuntimeException("constraint violation");
            var ex = new DatabaseException("Insert failed", cause);

            assertThat(ex.isTransientFailure()).isFalse();
        }

        @Test
        @DisplayName("extends DomainException")
        void constructor_extendsDomainException() {
            var ex = new DatabaseException("fail", new RuntimeException());

            assertThat(ex).isInstanceOf(DomainException.class);
            assertThat(ex).isInstanceOf(RuntimeException.class);
        }
    }
}

package com.acmebank.onboarding.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Domain Exception Hierarchy")
class DomainExceptionTest {

  @Nested
  @DisplayName("DomainException base class")
  class DomainExceptionBaseTests {

    @Test
    @DisplayName("carries error code and message via subclass")
    void constructor_validArgs_carriesFields() {
      var ex = new EntityNotFoundException("Application", "uuid-123");

      assertThat(ex.getErrorCode()).isEqualTo("ENTITY_NOT_FOUND");
      assertThat(ex.getMessage()).contains("Application", "uuid-123");
      assertThat(ex.getCause()).isNull();
    }

    @Test
    @DisplayName("is a RuntimeException (unchecked)")
    void domainException_isRuntimeException() {
      var ex = new EntityNotFoundException("X", "Y");
      assertThat(ex).isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("is sealed (only EntityNotFoundException permitted)")
    void domainException_isSealed() {
      assertThat(DomainException.class).isSealed();
      assertThat(DomainException.class.getPermittedSubclasses())
          .containsExactly(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("rejects null entityType (validates message null-check)")
    void constructor_nullEntityType_throwsNPE() {
      assertThatThrownBy(() -> new EntityNotFoundException(null, "id"))
          .isInstanceOf(NullPointerException.class);
    }
  }
}

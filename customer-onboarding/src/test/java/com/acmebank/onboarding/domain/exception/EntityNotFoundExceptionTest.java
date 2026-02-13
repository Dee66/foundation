package com.acmebank.onboarding.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("EntityNotFoundException")
class EntityNotFoundExceptionTest {

  @Nested
  @DisplayName("Constructor")
  class ConstructorTests {

    @Test
    @DisplayName("formats message as 'type not found: id'")
    void constructor_validArgs_formatsMessage() {
      var ex = new EntityNotFoundException("Document", "doc-456");

      assertThat(ex.getMessage()).isEqualTo("Document not found: doc-456");
    }

    @Test
    @DisplayName("sets error code to ENTITY_NOT_FOUND")
    void constructor_validArgs_setsErrorCode() {
      var ex = new EntityNotFoundException("Account", "acc-789");

      assertThat(ex.getErrorCode()).isEqualTo("ENTITY_NOT_FOUND");
    }

    @Test
    @DisplayName("rejects null entityType")
    void constructor_nullEntityType_throwsNPE() {
      assertThatThrownBy(() -> new EntityNotFoundException(null, "id-1"))
          .isInstanceOf(NullPointerException.class)
          .hasMessageContaining("entityType");
    }

    @Test
    @DisplayName("rejects null identifier")
    void constructor_nullIdentifier_throwsNPE() {
      assertThatThrownBy(() -> new EntityNotFoundException("Customer", null))
          .isInstanceOf(NullPointerException.class)
          .hasMessageContaining("identifier");
    }
  }

  @Nested
  @DisplayName("Inheritance")
  class InheritanceTests {

    @Test
    @DisplayName("extends DomainException")
    void class_extendsDomainException() {
      var ex = new EntityNotFoundException("X", "Y");

      assertThat(ex).isInstanceOf(DomainException.class);
    }

    @Test
    @DisplayName("extends RuntimeException")
    void class_extendsRuntimeException() {
      var ex = new EntityNotFoundException("X", "Y");

      assertThat(ex).isInstanceOf(RuntimeException.class);
    }
  }

}

package com.acmebank.onboarding.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("EntityNotFoundException")
class EntityNotFoundExceptionTest {

  @Nested
  @DisplayName("Constructor")
  class ConstructorTests {

    @Test
    @DisplayName("sets entity type and identifier fields")
    void constructor_validArgs_setsFields() {
      var ex = new EntityNotFoundException("Customer", "abc-123");

      assertThat(ex.getEntityType()).isEqualTo("Customer");
      assertThat(ex.getIdentifier()).isEqualTo("abc-123");
    }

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

  @Nested
  @DisplayName("Getters")
  class GetterTests {

    @Test
    @DisplayName("getEntityType returns the entity type")
    void getEntityType_returnsEntityType() {
      var ex = new EntityNotFoundException("Application", "app-001");

      assertThat(ex.getEntityType()).isEqualTo("Application");
    }

    @Test
    @DisplayName("getIdentifier returns the identifier")
    void getIdentifier_returnsIdentifier() {
      var ex = new EntityNotFoundException("Application", "app-001");

      assertThat(ex.getIdentifier()).isEqualTo("app-001");
    }

    @Test
    @DisplayName("message contains both entity type and identifier")
    void getMessage_containsBothValues() {
      var ex = new EntityNotFoundException("Profile", "prof-999");

      assertThat(ex.getMessage()).contains("Profile").contains("prof-999");
    }
  }
}

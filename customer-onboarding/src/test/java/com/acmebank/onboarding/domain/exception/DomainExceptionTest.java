package com.acmebank.onboarding.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Domain Exception Hierarchy")
class DomainExceptionTest {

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
}

package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ErrorResponse")
class ErrorResponseTest {

  @Nested
  @DisplayName("compact constructor")
  class CompactConstructorTests {

    @Test
    @DisplayName("null fieldErrors defaults to empty list")
    void constructor_nullFieldErrors_defaultsToEmptyList() {
      var response =
          new ErrorResponse(Instant.now(), 400, "Bad Request", "msg", "/api", "corr-1", null);

      assertThat(response.fieldErrors()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("fieldErrors list is defensively copied")
    void constructor_mutableList_isDefensivelyCopied() {
      var mutableList = new ArrayList<>(List.of(new ErrorResponse.FieldError("name", "required")));
      var response =
          new ErrorResponse(
              Instant.now(), 400, "Bad Request", "msg", "/api", "corr-1", mutableList);

      mutableList.add(new ErrorResponse.FieldError("email", "invalid"));

      assertThat(response.fieldErrors()).hasSize(1);
    }
  }
}

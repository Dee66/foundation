package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ApiResponse")
class ApiResponseTest {

  @Nested
  @DisplayName("factory methods")
  class FactoryMethodTests {

    @Test
    @DisplayName("ok() creates 200 response with data")
    void ok_withData_creates200() {
      ApiResponse<String> response = ApiResponse.ok("hello");

      assertThat(response.status()).isEqualTo(200);
      assertThat(response.data()).isEqualTo("hello");
      assertThat(response.message()).isNull();
      assertThat(response.timestamp()).isNotNull();
      assertThat(response.timestamp()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    @DisplayName("ok() with message creates 200 response with message")
    void ok_withMessage_creates200WithMessage() {
      ApiResponse<String> response = ApiResponse.ok("data", "Success");

      assertThat(response.status()).isEqualTo(200);
      assertThat(response.data()).isEqualTo("data");
      assertThat(response.message()).isEqualTo("Success");
    }

    @Test
    @DisplayName("created() creates 201 response")
    void created_withData_creates201() {
      ApiResponse<Integer> response = ApiResponse.created(42);

      assertThat(response.status()).isEqualTo(201);
      assertThat(response.data()).isEqualTo(42);
      assertThat(response.message()).isNull();
    }

    @Test
    @DisplayName("noContent() creates 204 response with no data")
    void noContent_creates204WithNoData() {
      ApiResponse<?> response = ApiResponse.noContent();

      assertThat(response.status()).isEqualTo(204);
      assertThat(response.data()).isNull();
      assertThat(response.message()).isNull();
    }
  }

  @Nested
  @DisplayName("generic type support")
  class GenericTypeTests {

    @Test
    @DisplayName("works with record types")
    void ok_withRecord_createsTypedResponse() {
      record TestDto(String name, int age) {}
      ApiResponse<TestDto> response = ApiResponse.ok(new TestDto("Alice", 30));

      assertThat(response.data().name()).isEqualTo("Alice");
      assertThat(response.data().age()).isEqualTo(30);
    }

    @Test
    @DisplayName("works with null data")
    void ok_withNullData_creates200() {
      ApiResponse<String> response = ApiResponse.ok(null);

      assertThat(response.status()).isEqualTo(200);
      assertThat(response.data()).isNull();
    }
  }

  @Nested
  @DisplayName("status code validation")
  class StatusCodeValidationTests {

    @Test
    @DisplayName("rejects status below 100")
    void constructor_statusBelow100_throwsIllegalArgument() {
      assertThatThrownBy(() -> new ApiResponse<>(Instant.now(), 99, "data", null))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("99");
    }

    @Test
    @DisplayName("accepts status exactly 100")
    void constructor_status100_accepted() {
      ApiResponse<String> response = new ApiResponse<>(Instant.now(), 100, "data", null);
      assertThat(response.status()).isEqualTo(100);
    }

    @Test
    @DisplayName("accepts status exactly 599")
    void constructor_status599_accepted() {
      ApiResponse<String> response = new ApiResponse<>(Instant.now(), 599, "data", null);
      assertThat(response.status()).isEqualTo(599);
    }

    @Test
    @DisplayName("rejects status above 599")
    void constructor_statusAbove599_throwsIllegalArgument() {
      assertThatThrownBy(() -> new ApiResponse<>(Instant.now(), 600, "data", null))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("600");
    }

    @Test
    @DisplayName("rejects negative status")
    void constructor_negativeStatus_throwsIllegalArgument() {
      assertThatThrownBy(() -> new ApiResponse<>(Instant.now(), -1, "data", null))
          .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("rejects zero status")
    void constructor_zeroStatus_throwsIllegalArgument() {
      assertThatThrownBy(() -> new ApiResponse<>(Instant.now(), 0, "data", null))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }
}

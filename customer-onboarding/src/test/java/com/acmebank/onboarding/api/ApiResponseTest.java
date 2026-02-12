package com.acmebank.onboarding.api;

import static org.assertj.core.api.Assertions.assertThat;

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

        @Test
        @DisplayName("of() creates response with custom status")
        void of_withStatus_createsCustomResponse() {
            ApiResponse<String> response = ApiResponse.of(202, "accepted");

            assertThat(response.status()).isEqualTo(202);
            assertThat(response.data()).isEqualTo("accepted");
        }

        @Test
        @DisplayName("of() with message creates response with custom status and message")
        void of_withStatusAndMessage_createsCustomResponse() {
            ApiResponse<String> response = ApiResponse.of(202, "accepted", "Processing...");

            assertThat(response.status()).isEqualTo(202);
            assertThat(response.data()).isEqualTo("accepted");
            assertThat(response.message()).isEqualTo("Processing...");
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
    @DisplayName("record semantics")
    class RecordSemanticsTests {

        @Test
        @DisplayName("equals and hashCode work for same content")
        void equals_sameContent_areEqual() {
            Instant now = Instant.now();
            ApiResponse<String> r1 = new ApiResponse<>(now, 200, "data", null);
            ApiResponse<String> r2 = new ApiResponse<>(now, 200, "data", null);

            assertThat(r1).isEqualTo(r2);
            assertThat(r1.hashCode()).isEqualTo(r2.hashCode());
        }

        @Test
        @DisplayName("toString contains fields")
        void toString_containsFields() {
            ApiResponse<String> response = ApiResponse.ok("test");
            String str = response.toString();

            assertThat(str).contains("200");
            assertThat(str).contains("test");
        }
    }
}

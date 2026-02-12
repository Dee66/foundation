package com.acmebank.onboarding.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Result")
class ResultTest {

    @Nested
    @DisplayName("success")
    class SuccessTests {

        @Test
        @DisplayName("isSuccess returns true")
        void success_isSuccess_returnsTrue() {
            Result<String> result = Result.success("hello");
            assertThat(result.isSuccess()).isTrue();
            assertThat(result.isFailure()).isFalse();
        }

        @Test
        @DisplayName("value returns the wrapped value")
        void success_value_returnsValue() {
            Result<Integer> result = Result.success(42);
            assertThat(result.value()).isEqualTo(42);
        }

        @Test
        @DisplayName("failure() throws on a success")
        void success_failure_throws() {
            Result<String> result = Result.success("ok");
            assertThatThrownBy(result::failure)
                    .isInstanceOf(NoSuchElementException.class);
        }

        @Test
        @DisplayName("null value is rejected")
        void success_nullValue_throws() {
            assertThatThrownBy(() -> Result.success(null))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("failure")
    class FailureTests {

        @Test
        @DisplayName("isFailure returns true")
        void failure_isFailure_returnsTrue() {
            Result<String> result = Result.failure("ERR", "something broke");
            assertThat(result.isFailure()).isTrue();
            assertThat(result.isSuccess()).isFalse();
        }

        @Test
        @DisplayName("value() throws on a failure")
        void failure_value_throws() {
            Result<String> result = Result.failure("ERR", "nope");
            assertThatThrownBy(result::value)
                    .isInstanceOf(NoSuchElementException.class)
                    .hasMessageContaining("ERR");
        }

        @Test
        @DisplayName("failure() returns the error details")
        void failure_failure_returnsDetails() {
            Result<String> result = Result.failure("NOT_FOUND", "entity missing");
            Result.Failure<String> f = result.failure();

            assertThat(f.code()).isEqualTo("NOT_FOUND");
            assertThat(f.message()).isEqualTo("entity missing");
        }

        @Test
        @DisplayName("null code is rejected")
        void failure_nullCode_throws() {
            assertThatThrownBy(() -> Result.failure(null, "msg"))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("null message is rejected")
        void failure_nullMessage_throws() {
            assertThatThrownBy(() -> Result.failure("ERR", null))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("map")
    class MapTests {

        @Test
        @DisplayName("transforms success value")
        void map_success_transformsValue() {
            Result<Integer> result = Result.<String>success("hello").map(String::length);
            assertThat(result.value()).isEqualTo(5);
        }

        @Test
        @DisplayName("passes through failure unchanged")
        void map_failure_passesThroughUnchanged() {
            Result<Integer> result = Result.<String>failure("ERR", "fail").map(String::length);
            assertThat(result.isFailure()).isTrue();
            assertThat(result.failure().code()).isEqualTo("ERR");
        }
    }

    @Nested
    @DisplayName("flatMap")
    class FlatMapTests {

        @Test
        @DisplayName("chains successful operations")
        void flatMap_success_chains() {
            Result<Integer> result = Result.success("42")
                    .flatMap(s -> Result.success(Integer.parseInt(s)));
            assertThat(result.value()).isEqualTo(42);
        }

        @Test
        @DisplayName("short-circuits on first failure")
        void flatMap_failure_shortCircuits() {
            Result<Integer> result = Result.<String>failure("STEP1", "failed early")
                    .flatMap(s -> Result.success(Integer.parseInt(s)));
            assertThat(result.isFailure()).isTrue();
            assertThat(result.failure().code()).isEqualTo("STEP1");
        }

        @Test
        @DisplayName("propagates failure from mapped function")
        void flatMap_mappedFailure_propagates() {
            Result<Integer> result = Result.success("not-a-number")
                    .flatMap(s -> Result.failure("PARSE_ERR", "cannot parse"));
            assertThat(result.isFailure()).isTrue();
            assertThat(result.failure().code()).isEqualTo("PARSE_ERR");
        }
    }

    @Nested
    @DisplayName("orElseGet")
    class OrElseGetTests {

        @Test
        @DisplayName("returns success value when present")
        void orElseGet_success_returnsValue() {
            String result = Result.success("hello").orElseGet(() -> "fallback");
            assertThat(result).isEqualTo("hello");
        }

        @Test
        @DisplayName("returns fallback on failure")
        void orElseGet_failure_returnsFallback() {
            String result = Result.<String>failure("ERR", "fail").orElseGet(() -> "fallback");
            assertThat(result).isEqualTo("fallback");
        }
    }

    @Nested
    @DisplayName("onSuccess / onFailure")
    class CallbackTests {

        @Test
        @DisplayName("onSuccess executes on success")
        void onSuccess_success_executes() {
            AtomicBoolean called = new AtomicBoolean(false);
            Result.success("hi").onSuccess(v -> called.set(true));
            assertThat(called.get()).isTrue();
        }

        @Test
        @DisplayName("onSuccess does not execute on failure")
        void onSuccess_failure_doesNotExecute() {
            AtomicBoolean called = new AtomicBoolean(false);
            Result.failure("ERR", "fail").onSuccess(v -> called.set(true));
            assertThat(called.get()).isFalse();
        }

        @Test
        @DisplayName("onFailure executes on failure")
        void onFailure_failure_executes() {
            AtomicReference<String> code = new AtomicReference<>();
            Result.failure("MY_ERR", "msg").onFailure(f -> code.set(f.code()));
            assertThat(code.get()).isEqualTo("MY_ERR");
        }

        @Test
        @DisplayName("onFailure does not execute on success")
        void onFailure_success_doesNotExecute() {
            AtomicBoolean called = new AtomicBoolean(false);
            Result.success("ok").onFailure(f -> called.set(true));
            assertThat(called.get()).isFalse();
        }
    }

    @Nested
    @DisplayName("chaining")
    class ChainingTests {

        @Test
        @DisplayName("multi-step chain with all successes")
        void chain_allSuccesses_finalValueCorrect() {
            Result<String> result = Result.success(10)
                    .map(n -> n * 2)
                    .flatMap(n -> n > 0 ? Result.success(n) : Result.failure("NEG", "negative"))
                    .map(Object::toString);

            assertThat(result.value()).isEqualTo("20");
        }

        @Test
        @DisplayName("multi-step chain fails at intermediate step")
        void chain_intermediateFailure_shortCircuits() {
            Result<String> result = Result.success(-5)
                    .map(n -> n * 2)
                    .flatMap(n -> n > 0 ? Result.success(n) : Result.failure("NEG", "negative"))
                    .map(Object::toString);

            assertThat(result.isFailure()).isTrue();
            assertThat(result.failure().code()).isEqualTo("NEG");
        }
    }

    @Nested
    @DisplayName("pattern matching")
    class PatternMatchingTests {

        @Test
        @DisplayName("can use switch with sealed interface")
        void patternMatch_switchExpression_works() {
            Result<String> result = Result.success("data");

            String output = switch (result) {
                case Result.Success<String> s -> "Got: " + s.value();
                case Result.Failure<String> f -> "Error: " + f.code();
            };

            assertThat(output).isEqualTo("Got: data");
        }
    }
}

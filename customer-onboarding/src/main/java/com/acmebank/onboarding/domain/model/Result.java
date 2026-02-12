package com.acmebank.onboarding.domain.model;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A monadic container representing either a successful value or a failure.
 *
 * <p>Provides a functional alternative to exceptions for domain operations
 * that can fail in expected ways. Avoids the overhead and stack-trace cost
 * of exceptions for business rule violations while keeping a clean API.</p>
 *
 * <h3>Why this exists:</h3>
 * <p>ADR-002 (Error Handling) is undecided. The team might choose exceptions,
 * {@code Result<T>}, or a hybrid. Having this available means domain services
 * can use whichever pattern the spec dictates without changing infrastructure.</p>
 *
 * <h3>Usage:</h3>
 * <pre>{@code
 * // In a domain service:
 * public Result<Customer> onboard(OnboardingRequest request) {
 *     if (!isEligible(request)) {
 *         return Result.failure("INELIGIBLE", "Customer does not meet eligibility criteria");
 *     }
 *     Customer customer = createCustomer(request);
 *     return Result.success(customer);
 * }
 *
 * // In an application service / controller:
 * Result<Customer> result = service.onboard(request);
 * return result
 *     .map(c -> ApiResponse.created(c))
 *     .orElseGet(error -> ResponseEntity.badRequest().body(error));
 * }</pre>
 *
 * @param <T> type of the success value
 */
public sealed interface Result<T> {

    /**
     * Returns true if this result represents a success.
     */
    boolean isSuccess();

    /**
     * Returns true if this result represents a failure.
     */
    default boolean isFailure() {
        return !isSuccess();
    }

    /**
     * Returns the success value or throws if this is a failure.
     *
     * @return the success value
     * @throws NoSuchElementException if this is a failure
     */
    T value();

    /**
     * Returns the failure details or throws if this is a success.
     *
     * @return the failure
     * @throws NoSuchElementException if this is a success
     */
    Failure<T> failure();

    /**
     * Transforms the success value using the given function.
     * If this is a failure, returns the failure unchanged.
     *
     * @param mapper transformation function
     * @param <U>    result type
     * @return transformed result
     */
    <U> Result<U> map(Function<? super T, ? extends U> mapper);

    /**
     * Transforms the success value using a function that returns a Result.
     * Enables chaining operations that may each fail.
     *
     * @param mapper transformation function returning a Result
     * @param <U>    result type
     * @return the mapped result, or the original failure
     */
    <U> Result<U> flatMap(Function<? super T, ? extends Result<U>> mapper);

    /**
     * Returns the success value, or the result of the fallback if this is a failure.
     *
     * @param fallback supplier for the fallback value
     * @return the success value or fallback
     */
    T orElseGet(Supplier<? extends T> fallback);

    /**
     * Executes the action if this is a success.
     *
     * @param action action to execute with the success value
     * @return this result (for chaining)
     */
    Result<T> onSuccess(Consumer<? super T> action);

    /**
     * Executes the action if this is a failure.
     *
     * @param action action to execute with the failure
     * @return this result (for chaining)
     */
    Result<T> onFailure(Consumer<? super Failure<T>> action);

    // --- Factory methods ---

    /**
     * Creates a successful result.
     *
     * @param value the success value (must not be null)
     * @param <T>   value type
     * @return success result
     */
    static <T> Result<T> success(T value) {
        Objects.requireNonNull(value, "Success value must not be null");
        return new Success<>(value);
    }

    /**
     * Creates a failure result.
     *
     * @param code    machine-readable error code
     * @param message human-readable error message
     * @param <T>     value type (for type inference)
     * @return failure result
     */
    static <T> Result<T> failure(String code, String message) {
        return new Failure<>(code, message);
    }

    // --- Sealed implementations ---

    /**
     * Represents a successful result containing a value.
     */
    record Success<T>(T value) implements Result<T> {

        @Override
        public boolean isSuccess() {
            return true;
        }

        @Override
        public Failure<T> failure() {
            throw new NoSuchElementException("Cannot get failure from a success result");
        }

        @Override
        public <U> Result<U> map(Function<? super T, ? extends U> mapper) {
            return Result.success(mapper.apply(value));
        }

        @Override
        public <U> Result<U> flatMap(Function<? super T, ? extends Result<U>> mapper) {
            return mapper.apply(value);
        }

        @Override
        public T orElseGet(Supplier<? extends T> fallback) {
            return value;
        }

        @Override
        public Result<T> onSuccess(Consumer<? super T> action) {
            action.accept(value);
            return this;
        }

        @Override
        public Result<T> onFailure(Consumer<? super Failure<T>> action) {
            return this;
        }
    }

    /**
     * Represents a failed result containing an error code and message.
     *
     * @param code    machine-readable error code (e.g., "VALIDATION_FAILED")
     * @param message human-readable description
     */
    record Failure<T>(String code, String message) implements Result<T> {

        public Failure {
            Objects.requireNonNull(code, "Error code must not be null");
            Objects.requireNonNull(message, "Error message must not be null");
        }

        @Override
        public boolean isSuccess() {
            return false;
        }

        @Override
        public T value() {
            throw new NoSuchElementException("Cannot get value from a failure result: " + code + " — " + message);
        }

        @Override
        public Failure<T> failure() {
            return this;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <U> Result<U> map(Function<? super T, ? extends U> mapper) {
            return (Result<U>) this;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <U> Result<U> flatMap(Function<? super T, ? extends Result<U>> mapper) {
            return (Result<U>) this;
        }

        @Override
        public T orElseGet(Supplier<? extends T> fallback) {
            return fallback.get();
        }

        @Override
        public Result<T> onSuccess(Consumer<? super T> action) {
            return this;
        }

        @Override
        public Result<T> onFailure(Consumer<? super Failure<T>> action) {
            action.accept(this);
            return this;
        }
    }
}

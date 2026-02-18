# ADR-002: Error Handling Strategy

## Status

**Accepted**, implemented in code.

## Context

The application needs a consistent error-handling approach across all layers. Options
considered: exception-based hierarchy, `Result<T>` monads, or a hybrid approach.

## Decision

Use an **exception-based hierarchy** rooted at `DomainException`:

- `DomainException` (sealed abstract base) carries a machine-readable `errorCode`.
- `EntityNotFoundException` (final) extends `DomainException` for missing entities.
- `ApiExceptionHandler` (`@RestControllerAdvice`) maps exceptions to HTTP responses with
  correlation ID, timestamp, error code, and user-safe message.
- Stack traces are never exposed to clients (`server.error.include-stacktrace: never`).

## Consequences

### Positive

- Simple, idiomatic Java, no new abstractions to learn.
- Clean separation: domain throws, API layer translates.
- Correlation ID propagation via MDC for traceability.

### Negative

- Exceptions are expensive (stack trace capture), but acceptable for error paths.
- Requires discipline to not use exceptions for control flow.

### Risks

- New team members may throw raw `RuntimeException`, mitigated by ArchUnit rule
  enforcing `DomainException` hierarchy for domain layer throws.

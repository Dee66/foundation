# ADR-004: Synchronous vs Asynchronous

## Status

Proposed — REST confirmed as primary; async scope TBD.

## Context

Customer onboarding involves multiple external service calls (identity verification,
biometric matching, document scanning, CIF lookup). These can be handled synchronously
(request-response) or asynchronously (event-driven with SNS/SQS).

## Options

1. **Fully synchronous** — REST endpoints, virtual threads handle I/O blocking.
2. **Fully asynchronous** — event-driven with SNS/SQS, eventual consistency.
3. **Hybrid** — REST for user-facing APIs, SNS/SQS for background processing
   (virus scanning, notification delivery, audit logging).

## Decision

REST confirmed as the primary communication pattern. Virtual threads
(`spring.threads.virtual.enabled: true`) are already enabled, making synchronous
I/O efficient without reactive complexity.

Async scope (SNS/SQS for background tasks like virus scanning, notifications)
is still TBD. SNS/SQS dependencies were removed from the scaffolding during
cleanup -- they would need to be re-added if the hybrid approach is chosen.
The decision depends on performance requirements and SLA targets from product.

## Consequences

### Positive
- Virtual threads eliminate thread-pool exhaustion for sync paths
- Simpler debugging for the happy path (synchronous request tracing)
- No premature infrastructure (SNS/SQS can be added when needed)

### Negative
- If async is needed later, SNS/SQS infrastructure must be re-scaffolded
- Background operations (virus scan, notifications) may block request threads

### Risks
- High-volume onboarding may require async for slow external calls (DHA, biometrics)

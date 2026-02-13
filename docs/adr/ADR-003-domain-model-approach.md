# ADR-003: Domain Model Approach

## Status

Proposed — awaiting Day 1 requirements.

## Context

The domain model can follow an anemic model (data-only entities, logic in services) or
rich DDD (behaviour on aggregates, value objects, domain events). The choice affects
test strategy, code organisation, and onboarding complexity.

## Options

1. **Anemic model** — entities are data holders, business logic in application services.
2. **Rich DDD** — aggregates enforce invariants, value objects for identity concepts.
3. **Hybrid** — start anemic, promote to rich DDD as invariants emerge.

## Decision

Deferred. `BaseEntity` and `SoftDeletable` provide the foundation for either approach.
Decision depends on the complexity of onboarding workflows (state machines, multi-step
validation, approval chains).

## Consequences

Decision will affect:
- Where validation logic lives (entity vs service)
- How state transitions are modelled
- Whether domain events are needed
- Testing strategy (unit vs integration ratio)

# ADR-001: Module Structure

## Status

Proposed — awaiting Day 1 requirements to finalise.

## Context

The project needs to decide between a single Maven module (monolith) and a multi-module
layout (e.g., `domain`, `application`, `infrastructure`, `api`). Multi-module enforces
hexagonal boundaries at build time but adds complexity. ArchUnit already enforces layer
dependencies in a single module (18 rules, all passing).

## Options

1. **Single module** — simpler build, ArchUnit enforces boundaries, split later if needed.
2. **Multi-module** — compile-time boundary enforcement, slower builds, merge conflicts.

## Decision

Deferred. Current single-module with ArchUnit enforcement is sufficient for scaffolding.
Re-evaluate once the number of domain aggregates and team size are known.

## Consequences

### If single module
- Faster builds, simpler CI
- Risk of accidental layer violation (mitigated by ArchUnit)

### If multi-module
- Hard compile-time boundaries
- More complex dependency management

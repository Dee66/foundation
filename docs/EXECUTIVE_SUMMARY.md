# Customer Onboarding Backend — Executive Summary

**Date**: 2026-02-12  
**Status**: Phase 0 (Infrastructure Scaffolding) — Pre-Requirements  
**Build**: Passing (408 tests, 0 failures, all static analysis green)

---

## What This Is

A production-grade backend scaffold for Acmebank's customer onboarding system, built on Spring Boot 3.4 and Java 21. It provides the **infrastructure skeleton** that the team will fill in once business requirements arrive on Day 1.

Think of it as a house with the foundation, plumbing, electrical wiring, and security system installed — but no interior walls or furniture yet. Those come from the product specification.

## What It Can Do Today

| Capability | Status | Detail |
|-----------|--------|--------|
| **Build & deploy** | Ready | Fat JAR, Maven build, CI-ready |
| **Database connectivity** | Ready | PostgreSQL via Flyway migrations, connection pooling |
| **Security framework** | Ready | Spring Security, CORS headers, secrets management |
| **API structure** | Ready | Versioned REST API with OpenAPI/Swagger docs |
| **Error handling** | Ready | Standardised error responses with correlation IDs |
| **Logging & monitoring** | Ready | Structured JSON logs, PII masking, Prometheus metrics |
| **Resilience** | Ready | Circuit breakers, retries, rate limiting (Resilience4j) |
| **External service integration** | Interfaces only | AWS S3, Rekognition, SNS/SQS, DHA — ports defined, no business implementation |
| **Business logic** | Blocked | Waiting for Day 1 requirements specification |

## What Is NOT Here (By Design)

These are intentionally absent until the product specification is delivered:

- **Customer entity, Application entity** — no domain model exists yet
- **API endpoints** — no POST /applications, no GET /customers
- **Database tables** — no business data schema
- **Workflows** — no onboarding process steps
- **Validation rules** — no business constraints (age limits, amounts, etc.)

## Key Numbers

| Metric | Value |
|--------|-------|
| Production source files | 72 |
| Test source files | 51 |
| Automated tests | 408 |
| Test pass rate | 100% |
| Static analysis | Clean (SpotBugs, PMD, Spotless) |
| Lines of code (estimate) | ~8,000 production |
| Pending architectural decisions | 5 (documented as ADRs) |

## Architecture Decisions Pending

Five decisions require team/product input before implementation can proceed:

| # | Decision | Impact | Options |
|---|----------|--------|---------|
| ADR-001 | Module structure | How code is organised | Single module vs multi-module Maven |
| ADR-002 | Error handling | How failures propagate | Exceptions vs Result monad vs hybrid |
| ADR-003 | Domain model | How business entities behave | Anemic (simple) vs Rich DDD |
| ADR-004 | Sync vs async | How services communicate | REST vs events vs hybrid |
| ADR-005 | Authentication | How users authenticate | JWT vs session vs identity provider |

## Risk Assessment

| Risk | Severity | Mitigation |
|------|----------|------------|
| Requirements change after build starts | Medium | Hexagonal architecture isolates changes |
| Team unfamiliar with patterns used | Low | Architecture tests enforce conventions automatically |
| Infrastructure dependency changes (AWS, DB) | Low | All external dependencies abstracted behind interfaces |
| Security gaps | Low | OWASP Top 10 mitigations documented; security headers pre-configured |

## Technology Stack

| Component | Choice | Rationale |
|-----------|--------|-----------|
| Language | Java 21 | LTS, virtual threads for performance |
| Framework | Spring Boot 3.4.2 | Industry standard, Acmebank ecosystem |
| Database | PostgreSQL | ACID compliance, JSON support, enterprise-grade |
| Cloud | AWS (af-south-1) | Cape Town region for POPIA data residency |
| Resilience | Resilience4j 2.2 | Circuit breakers for external service calls |
| Docs | SpringDoc/OpenAPI | Auto-generated API documentation |

## What Happens Next

1. **Day 1**: Product delivers requirements → team defines bounded contexts
2. **Week 1**: Resolve 5 ADRs → decide module structure, error handling, domain model, communication, auth
3. **Week 2+**: Build domain model, API endpoints, database schema on top of this scaffold
4. **Parallel**: FICA/POPIA compliance hooks ready for activation

## Simplification Audit (2026-02-12)

The codebase was audited for speculative code that assumed business requirements before they were specified. **36 files were removed** (20 production, 16 test) including:

- Transactional outbox pattern (async messaging) — deferred to ADR-004
- Result monad (functional error handling) — deferred to ADR-002
- Document upload/validation chain — no upload endpoint specified yet
- Test vertical slice (TestEntity CRUD) — served its purpose, cleaned up

The `speculative-patterns` git branch preserves the removed code for reference. All 408 remaining tests pass.

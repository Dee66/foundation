# Customer Onboarding Backend — Foundation Proposal

## The Problem

When the spec arrives, the team will need a backend that handles customer onboarding for business banking. If we start from scratch on Day 1, the first two weeks look like this:

- **Days 1–3**: Maven setup, Spring Boot boilerplate, database connectivity, Docker, CI pipeline
- **Days 4–5**: Logging (with PII masking — POPIA mandates it), security headers, CORS
- **Days 6–7**: Error handling, API conventions, correlation IDs, pagination
- **Days 8–10**: Integration patterns for DHA/CIF/S3/Rekognition, circuit breakers, retry policies
- **Week 2**: First feature. Maybe.

This is time spent solving the same problems every Spring Boot backend in the bank solves. None of it is unique to customer onboarding.

## What We Built

A production-grade Spring Boot skeleton. **Zero business logic, 100% infrastructure plumbing.**

Here is what it handles:

| Concern | What's in place |
|---------|----------------|
| **Compliance logging** | Structured JSON logs with automatic PII masking — SA ID numbers, phone numbers, and emails are redacted before they reach log storage |
| **Audit trail** | Database migration for compliance audit table — every data change recorded for FICA/POPIA |
| **Request tracing** | Correlation IDs propagated through every log line and outbound HTTP call |
| **Idempotency** | POST/PUT/PATCH requests with duplicate `Idempotency-Key` replay cached responses — critical for banking where double-processing is unacceptable |
| **External systems** | Integration ports defined for DHA, CIF, S3, Rekognition, SNS/SQS, Secrets Manager — each with a working mock for local development |
| **API conventions** | Versioned endpoints (`/api/v1/...`), standardised error responses, pagination support |
| **Security** | OWASP headers, CORS policy per environment, stateless sessions |
| **Resilience** | Circuit breaker, retry, rate limiter, and bulkhead configurations ready for DHA and other unreliable providers |
| **CI pipeline** | Four quality gates on every push: build + format, tests + coverage, static analysis, security scans (secrets + vulnerabilities) |
| **Local dev** | `docker compose up` gives you PostgreSQL 16 and LocalStack (S3/SNS/SQS) — zero AWS costs, no network dependency |
| **Architecture guard** | 18 ArchUnit rules that prevent the team from accidentally coupling layers — enforced on every build |

## What We Did NOT Build

- No domain entities (Customer, Application, Document — that requires the spec)
- No API endpoints (request/response models depend on the domain)
- No database schema beyond the audit table (schema depends on the domain model)
- No business rules, validation thresholds, or workflows
- No architectural decisions that depend on business context

Every deferred decision is documented in an Architecture Decision Record (ADR) with options, trade-offs, and a clear "decide on Day 1" marker. There are five ADRs ready for the team to discuss:

1. **Module structure** — monolith vs multi-module
2. **Error handling** — exceptions vs Result types
3. **Domain model** — anemic vs rich DDD
4. **Sync vs async** — REST vs event-driven for integrations
5. **Authentication** — JWT vs session vs identity provider

## What the Team Gets on Day 1

When the spec arrives, the team can:

1. **Write their first controller** — API versioning, error handling, correlation IDs, and idempotency work immediately. No wiring.
2. **Connect to external systems** — Inject `IdentityVerification`, `DocumentStorage`, or any port interface. Mock adapters return sensible responses locally; swap in real adapters when ready.
3. **Add their first entity** — Extend `BaseEntity`. UUID keys, optimistic locking, audit timestamps, and soft deletes are inherited.
4. **Push to GitHub** — Four CI gates run automatically. Coverage must stay above 80%.
5. **Run locally** — `docker compose up`, start the app, hit Swagger UI. No AWS credentials, no VPN.

## The Numbers

| Metric | Value |
|--------|-------|
| Production Java files | 48 |
| Test files | 45 |
| Test count | ~385 |
| Coverage threshold | 80% (enforced) |
| ArchUnit rules | 18 |
| CI quality gates | 4 |
| External system ports | 8 (each with mock adapter) |
| Lines of business logic | 0 |
| Flyway migrations | 1 (audit log only) |
| Days to replicate | 8–10 |

## Why Now

Every banking backend needs PII masking, audit trails, idempotent processing, and security headers. These requirements do not depend on the spec — they are regulatory constants. Building them before Day 1 means the team's first sprint is spent on features, not plumbing.

The risk of not doing this is straightforward: we do the same work later, under deadline pressure, with less testing and more shortcuts.

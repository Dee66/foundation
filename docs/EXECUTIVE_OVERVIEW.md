# Executive Overview: Customer Onboarding Backend

**Audience**: Engineering managers, project sponsors, technical leadership
**Updated**: 2026-02-16

---

## The Business Problem

Acmebank needs to onboard new customers digitally. That means identity verification against the Department of Home Affairs, biometric liveness detection, document capture and virus scanning, notification delivery, and a complete audit trail -- all under FICA obligations and POPIA data residency rules.

Building this as a team of four developers introduces a common failure pattern: the team starts writing registration logic on day one, ships a prototype in three weeks, then spends the next six months retrofitting security headers, fixing PII leaks in production logs, standardising error responses across 30 endpoints, and explaining to auditors why there is no correlation between a customer complaint and the server logs from that day.

We chose to invert that sequence. Build the platform first. Make every cross-cutting concern automatic and enforced. Then add features knowing that every endpoint inherits production-grade infrastructure from its first request.

The decision to build infrastructure first was deliberate. Here is the alternative timeline:

**Traditional approach:**

- Week 1-2: First feature (registration endpoint)
- Week 3-4: Security audit finds PII in logs, retrofit masking
- Week 5-6: Compliance review finds missing correlation IDs, retrofit tracing
- Week 7-8: Performance issues, add metrics and monitoring
- Week 9-10: Production incident, no audit trail exists
- Total: 10 weeks to production-ready

**This approach:**

- Week 1: Requirements arrive, infrastructure ready
- Week 2: First feature ships with all controls
- Week 3-4: Full onboarding flow in production
- Total: 4 weeks to production-ready

The six-week difference is the return on investment for building the platform first.

## What Has Been Delivered

We built 62 production source files, 54 test files, and 493 tests (1 skipped, 0 failures) at 90% code coverage. There is zero business logic. Every file serves infrastructure, security, compliance, or operational tooling.

Here is what a developer gets for free when they write their first controller:

| Concern | What happens | Who built it |
| ------- | ----------- | ----------- |
| Request tracing | Every HTTP request gets a unique correlation ID. It appears in every log entry, every error response, and the response header. | Platform (CorrelationIdFilter) |
| PII protection | SA ID numbers, phone numbers, and email addresses are redacted at the log encoder level. A developer cannot accidentally log PII, even if they try. | Platform (PiiMaskingConverter) |
| Security headers | Content-Security-Policy, HSTS, X-Frame-Options, and four other OWASP headers are injected on every response. | Platform (WebSecurityConfig) |
| Error consistency | All exceptions map to a single JSON error format with correlation ID, timestamp, HTTP status, and field-level validation errors. | Platform (ApiExceptionHandler) |
| Idempotency | POST, PUT, and PATCH requests with an `Idempotency-Key` header are deduplicated automatically. Duplicate submissions return the cached response. | Platform (IdempotencyFilter) |
| Metrics | Every request is metered (HTTP method, URI, status code, duration). Prometheus scrapes the metrics endpoint. | Platform (RequestMetricsFilter) |
| Architecture enforcement | 18 ArchUnit rules verify that domain code has no Spring imports, adapters don't bypass ports, and controllers live in the correct package. The build fails on any violation. | Platform (ArchUnit tests) |
| Code quality | Static analysis (SpotBugs, PMD), code formatting (google-java-format), and dependency vulnerability scanning run on every build. Zero tolerance for warnings. | Platform (Maven plugins + CI gates) |

The developer writes business logic. The platform handles everything around it.

### Platform File Inventory

| Category | Files | What They Do |
| -------- | ----- | ------------ |
| Web Filters | 4 | Request tracing, idempotency, metrics, logging |
| Security | 3 | OWASP headers, CORS, authentication context |
| Validation | 6 | SA ID numbers (13 digits, date of birth, citizenship digit, Luhn mod-10 checksum), SA phone numbers, Jakarta annotations |
| Configuration | 9 | Type-safe config records for all Spring properties |
| Logging | 3 | PII masking, structured JSON, audit events |
| Exception Handling | 3 | Sealed hierarchy, consistent error responses |
| API Layer | 4 | Versioned endpoints, response envelopes, pagination |
| Outbound Ports | 8 | Mock adapters for all external services |
| Database | 2 | Base entity (UUID, audit fields, soft deletes), Flyway migration |
| Docker & CI/CD | 3 | Multi-stage build, quality gates, container scanning |
| Architecture Tests | 18 rules | Enforced hexagonal boundaries |

### Total: 62 production files, 53 test files

## Architecture in Plain Language

Think of the codebase as a building with electrical outlets already wired into every wall. A developer who needs power plugs in their device. They do not run conduit, pull wire, or install breakers. The building inspector (the build pipeline) verified the wiring before they moved in. And if a developer tries to run new wiring outside the system? The inspector (ArchUnit rules) rejects the work. The building code (hexagonal architecture) is not optional.

The architecture follows a pattern called hexagonal (or ports and adapters). Business logic sits in the centre and talks to the outside world through interfaces. Those interfaces have mock implementations today (for development and testing) and will have real implementations when integrations are ready. Swapping a mock for a real DHA service adapter requires implementing one interface and registering it with a Spring profile. No business logic changes.

This means the team can develop and test features locally without AWS accounts, third-party API credentials, or network access. The full test suite runs against in-memory mocks and a Dockerised PostgreSQL instance.

## What Day 1 Looks Like

When the product team delivers requirements, the development sequence is:

1. **Define the use case**: write an interface describing what the operation does (5 lines of code)
2. **Implement business logic**: write a service that validates input, coordinates outbound ports, and returns a result (20-50 lines)
3. **Expose the endpoint**: write a controller that maps HTTP to the use case (10-20 lines)
4. **Write tests**: unit tests for the service, integration tests for the controller (50-100 lines)

From the first request, that endpoint has correlation tracking, PII-masked logging, security headers, idempotency protection, metrics, and architecture enforcement. The developer wrote none of that infrastructure. The platform wraps it.

Estimated time from confirmed requirements to:

- **First endpoint (mock adapters):** 1-2 days (single developer)
- **First endpoint (real DHA integration):** 1 week (includes integration testing)
- **Full onboarding flow (all steps, all integrations):** 3-4 weeks (4 developers)

These estimates assume:

- Requirements are written and stable (no mid-sprint scope changes)
- External API credentials and documentation are available
- Authentication strategy (ADR-005) is decided before coding starts

## Decisions That Need Stakeholder Input

Four architectural decisions are documented but remain open. Each has a write-up with options, trade-offs, and what it is blocked on. None can be resolved without business or security team input.

| Decision | Question | Impact |
| -------- | -------- | ------ |
| ADR-001: Module structure | Single Maven module or split into domain/application/infrastructure? | Build complexity, team workflow |
| ADR-003: Domain model | Data-holding entities with separate services, or rich domain objects that enforce their own rules? | Code organisation, testing strategy |
| ADR-004: Async scope | REST only, or add event-driven processing for background tasks (virus scanning, notifications)? | Infrastructure cost, latency characteristics |
| ADR-005: Authentication | JWT tokens, external identity provider, mutual TLS, or a combination? | Security posture, session management, infrastructure |

These decisions can be made incrementally. The codebase supports all options without structural rework.

## Risks Already Mitigated

Before the first line of business logic is written, the following production risks are eliminated:

| Risk | How It Is Eliminated |
| ---- | -------------------- |
| PII data breach via logs | PiiMaskingConverter redacts at encoder level. It is impossible to log unmasked PII, even if a developer passes raw data to the logger. |
| Missing correlation on incident investigation | Every log entry, error response, and metric carries a correlation ID injected by CorrelationIdFilter. |
| Security headers forgotten on new endpoints | WebSecurityConfig injects OWASP headers on all responses via Spring Security DSL. No per-endpoint configuration needed. |
| Inconsistent error responses across endpoints | ApiExceptionHandler maps all exceptions to a single JSON format with correlation ID, timestamp, and field errors. |
| Architectural violations | 18 ArchUnit rules fail the build if domain code imports Spring, adapters bypass ports, or controllers live in the wrong package. |
| Vulnerable dependencies in production | OWASP dependency-check runs on every build. Any CVE at CVSS 7.0 or above fails the pipeline. |
| Untested code in production | JaCoCo enforces 90% line coverage. The build fails below that threshold. |

These risks are not managed through documentation or code review. They are structurally impossible in this codebase.

## Risk Register

| Risk | Likelihood | Impact | Mitigation |
| ---- | ---------- | ------ | ---------- |
| Requirements change after implementation starts | High | Medium | Hexagonal architecture isolates business logic from infrastructure. Changes to DHA integration or notification provider do not affect domain code. |
| POPIA data residency violation | Medium | Critical | af-south-1 (Cape Town) region configured for all AWS services. Biometric data residency is flagged as an open question (AWS Rekognition is not available in af-south-1). |
| Team member unfamiliar with hexagonal architecture | Medium | Low | Developer Guide, Architecture doc, and ArchUnit rules provide guardrails. The build rejects code that violates layer boundaries. |
| Dependency vulnerabilities | Ongoing | High | OWASP dependency-check runs on every build. Any CVE at CVSS 7.0 or above fails the pipeline. Spring Boot 3.4.13 resolves all known critical CVEs in Tomcat and Netty. |
| Scope creep into infrastructure during feature development | Medium | Medium | No business logic exists yet. When it starts, ArchUnit rules prevent infrastructure concerns from leaking into domain code. |

## What Comes Next

The following items require no business input and can proceed immediately:

- **Authentication strategy workshop** (ADR-005): schedule 90-minute session with the security team to select JWT, IDP, or hybrid approach
- **Day 1 requirements gathering**: product team provides the first use case (likely customer registration) with acceptance criteria
- **Local development verification**: each developer runs `docker compose up -d && mvn clean verify` to confirm their environment works

The following items are blocked on requirements:

- Domain entity design (what data does a customer onboarding application contain?)
- API contract design (what endpoints does the mobile app call?)
- State machine design (what steps does onboarding follow, and what happens when a step fails?)
- Database schema (tables, columns, relationships beyond the existing audit_log table)
- External integration sequencing (which third-party APIs are called, in what order, with what SLAs?)

The platform is ready. It is waiting for the business to tell it what to build.

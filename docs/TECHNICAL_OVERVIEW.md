# Technical Overview

**Audience**: Developers joining the project, architects conducting reviews
**Last updated**: 2026-02-13
**Build status**: 493 tests, 0 failures, BUILD SUCCESS
**Context**: For the value proposition, see [README](../README.md). For design decisions, see [Architecture](ARCHITECTURE.md). This document is the complete technical reference.

---

## At a Glance

| Metric | Value |
| -------- | ------- |
| Language | Java 21 (Temurin 21.0.10) |
| Framework | Spring Boot 3.4.13 |
| Build tool | Maven 3.9.12 |
| Database | PostgreSQL 16 (H2 for unit tests) |
| Architecture | Hexagonal (ports & adapters), ArchUnit-enforced |
| Test count | 493 (JUnit 5 + ArchUnit + Testcontainers) |
| Coverage | 91% line (90% threshold enforced by JaCoCo) |
| Production files | 62 (50 Java + 12 package-info) |
| Test files | 53 |
| Security | Deny-by-default (pre-authentication, pending ADR-005) |
| Domain stage | Infrastructure-only platform. No business logic. |

---

## Project Structure

```text
customer-onboarding/
├── pom.xml
├── spotbugs-exclude.xml
├── owasp-suppressions.xml
├── src/
│   ├── main/
│   │   ├── java/com/acmebank/onboarding/
│   │   │   ├── CustomerOnboardingApplication.java
│   │   │   ├── application/
│   │   │   │   └── port/
│   │   │   │       ├── in/                           # Inbound ports (empty)
│   │   │   │       └── out/                          # 8 outbound port interfaces
│   │   │   ├── domain/
│   │   │   │   ├── exception/                        # DomainException (sealed), EntityNotFoundException (final)
│   │   │   │   └── model/                            # BaseEntity, SoftDeletable
│   │   │   └── infrastructure/
│   │   │       ├── adapter/
│   │   │       │   ├── aws/                          # AwsSecretsManagerAdapter
│   │   │       │   └── mock/                         # 8 dev-profile mock adapters
│   │   │       ├── config/                           # 9 Spring config classes
│   │   │       ├── logging/                          # AuditEvent, AuditLogger, PiiMaskingConverter
│   │   │       ├── security/                         # AuthenticationContext, SecurityContextHolder
│   │   │       ├── validation/                       # @SaIdNumber, @SaPhoneNumber + validators
│   │   │       └── web/                              # Filters, response envelopes, versioning
│   │   │           └── exception/                    # ApiExceptionHandler
│   │   └── resources/
│   │       ├── application.yml                       # Base config
│   │       ├── application-dev.yml                   # Dev profile (LocalStack, PostgreSQL)
│   │       ├── application-staging.yml               # Staging profile
│   │       ├── application-prod.yml                  # Production profile
│   │       ├── logback-spring.xml                    # Structured JSON + PII masking
│   │       └── db/migration/V001__create_audit_log.sql
│   └── test/
│       ├── java/com/acmebank/onboarding/
│       │   ├── CustomerOnboardingApplicationTest.java
│       │   ├── application/                          # Port contract tests
│       │   ├── architecture/                         # 18 ArchUnit rules
│       │   ├── domain/                               # Exception + model tests
│       │   └── infrastructure/                       # Adapter, config, filter, validation tests
│       └── resources/application.yml                 # Test profile config
├── docker-compose.yml                                # PostgreSQL 16 + LocalStack 3
├── Dockerfile                                        # 3-stage build (JDK → jlink JRE → Alpine 3.21)
└── .github/workflows/quality-gates.yml               # 5-gate CI/CD pipeline
```

---

## Outbound Ports

All 8 port interfaces live in `application.port.out`. They are pure Java: zero Spring annotations, zero framework dependencies.

| Port | Adapter | Purpose |
| ------ | --------- | --------- |
| `BiometricVerification` | Mock | Face matching, liveness detection |
| `CustomerInformationService` | Mock | Customer lookup by ID |
| `DocumentStorage` | Mock | Upload/download file storage (S3 abstraction) |
| `IdempotencyStore` | Mock | POST/PUT/PATCH request deduplication |
| `IdentityVerification` | Mock | DHA identity verification |
| `NotificationService` | Mock | SMS/email dispatch |
| `SecretsClient` | Mock + `AwsSecretsManagerAdapter` | Secrets retrieval with TTL cache |
| `VirusScanner` | Mock | File malware scanning |

### Mock Adapters

All 8 mock adapters are `@Profile("dev")` and `@Component`. They use in-memory data structures (ConcurrentHashMap, hardcoded returns) and require no external services. The test profile autowires them automatically.

### AwsSecretsManagerAdapter

The only real AWS adapter. Conditional on `aws.region` being set. Features:

- TTL-based caching (default 1 hour)
- `Clock`-injected for testable TTL expiry (no `Thread.sleep` in tests)
- Secret names masked in error logs (shows first 4 chars only)
- Live in dev profile against LocalStack; not loaded in test profile

---

## Domain Layer

### BaseEntity

Abstract JPA entity providing:

- UUID primary key (auto-generated)
- Optimistic locking (`@Version`)
- Audit fields: `createdAt`, `updatedAt`, `createdBy`, `updatedBy`
- JPA auditing via `@EntityListeners(AuditingEntityListener.class)`

### SoftDeletable

Interface contract for soft-delete entities:

- `deletedAt` / `deletedBy` fields
- `@SQLRestriction("deleted_at IS NULL")` for automatic filtering
- `markDeleted(String deletedBy)` and `restore()` lifecycle methods

### Exception Hierarchy

```text
DomainException (sealed, abstract)          → HTTP 400
└── EntityNotFoundException (final)         → HTTP 404
```

`DomainException` is sealed with `permits EntityNotFoundException`. Extending it requires updating the `permits` clause. Both classes enforce non-null parameters via `Objects.requireNonNull`.

---

## Web Layer

### Request Pipeline

```text
HTTP Request
  → WebSecurityConfig (CORS + OWASP headers)
  → CorrelationIdFilter (X-Correlation-ID → MDC)
  → IdempotencyFilter (POST/PUT/PATCH dedup via Idempotency-Key header)
  → RequestMetricsFilter (http.server.requests Micrometer timer)
  → RequestResponseLoggingFilter (DEBUG-level access log)
  → Spring Security (deny-by-default; actuator endpoints allowed)
  → Controller (none exist yet)
  → ApiExceptionHandler (exception → ErrorResponse)
```

### Response Envelopes

- **`ApiResponse<T>`**: wraps successful responses with `status`, `message`, `data`, `timestamp`
- **`PagedResponse<T>`**: extends with `page`, `size`, `totalElements`, `totalPages`
- **`ErrorResponse`**: error responses with `status`, `error`, `message`, `path`, `correlationId`, `timestamp`, `fieldErrors`

All use compact constructors with validation. `ApiResponse` validates status 100-599. `PagedResponse` uses `List.copyOf`. `ErrorResponse` uses `List.copyOf` for `fieldErrors`.

### API Versioning

`@ApiVersion(1)` on controllers adds `/api/v1/` prefix automatically via `ApiVersionRequestMappingHandler`.

---

## Security

### Current State

Spring Security is **deny-by-default**. Only actuator endpoints (`/actuator/health`, `/actuator/info`, `/actuator/prometheus`) are accessible. All other requests receive a 403 Forbidden with a JSON `ErrorResponse` including correlation ID. Full authentication/authorization is pending ADR-005.

Custom `AccessDeniedHandler` and `AuthenticationEntryPoint` produce error responses matching the standard `ErrorResponse` shape. Clients see the same JSON format for security errors as for validation errors.

### What's in Place

- **Deny-by-default access control**: Only explicitly allowed endpoints are reachable
- **OWASP headers** on all responses: Content-Type-Options, X-Frame-Options (DENY), HSTS, CSP, Cache-Control, Permissions-Policy, Referrer-Policy
- **CORS** deny-by-default: each profile explicitly sets allowed origins; empty list = reject all cross-origin requests
- **PII masking**: SA ID numbers, phone numbers, and email addresses are redacted at the Logback level by `PiiMaskingConverter`
- **Audit logging**: `AuditLogger` writes structured JSON events (SUCCESS/FAILURE/DENIED) using Logback `StructuredArguments`
- **AuthenticationContext**: Immutable record (userId, roles, permissions) with `Set.copyOf` for defensive immutability
- **SecurityContextHolder**: ThreadLocal-based context propagation (documented limitation with virtual threads)

### Correlation ID

Every request gets a UUID correlation ID (from `X-Correlation-ID` header or auto-generated). Stored in MDC, returned in response header, included in all error responses. Format: validated UUID pattern, max 64 chars.

---

## Logging

### Configuration

| Profile | Level | Output | PII Masking |
| --------- | ------- | -------- | ------------- |
| dev | DEBUG | Console + rolling file (7-day, 100MB) | Yes |
| staging | INFO | Console | Yes |
| prod | WARN | Console | Yes |
| test | DEBUG (AUDIT logger) | Console | Yes |

### Structured JSON

All log output uses `logstash-logback-encoder` for machine-parseable JSON. Every log entry includes `correlationId` from MDC.

### PII Masking

`PiiMaskingConverter` is a Logback `CompositeConverter` that replaces:

- SA ID numbers (13-digit patterns) → `[ID:REDACTED]`
- Phone numbers (+27/0 prefix patterns) → `[PHONE:REDACTED]`
- Email addresses → `[EMAIL:REDACTED]`

Applied at the log encoder level. PII never reaches log storage.

### Audit Trail

`AuditLogger` produces structured audit events containing: action, actor, outcome (SUCCESS/FAILURE/DENIED), resource type, resource ID, and optional metadata. Written to the `AUDIT` logger using `StructuredArguments.fields()`.

---

## Validation

### Custom Validators

| Annotation | Validates | Rule |
| ------------ | ---------- | ------ |
| `@SaIdNumber` | SA ID number | 13 digits, date of birth (month 01-12, valid day for month), citizenship digit (0 or 1), Luhn mod-10 checksum |
| `@SaPhoneNumber` | SA phone number | +27 or 0 prefix, exactly 9 digits after prefix |

Both use pre-compiled regex patterns. Both support null (null = valid, use `@NotNull` for required fields). Both implement Jakarta `ConstraintValidator`.

---

## Database

- **PostgreSQL 16** in all deployed environments, H2 (PostgreSQL mode) for unit tests
- **Flyway** manages migrations: `V001__create_audit_log.sql` (audit_log table with UUID PK, JSONB data, indexes)
- **HikariCP** connection pool:

| Profile | Pool Size | Connect Timeout | Leak Detection |
| --------- | ----------- | ---------------- | ---------------- |
| dev | 10 | 30s (default) | None |
| staging | 50 | 5s | 60s |
| prod | 100 | 5s | 60s |

- No business tables exist yet. Schema design awaits Day 1 requirements.

---

## Resilience

No resilience library is included yet. Add circuit breakers and retry policies when outbound adapters gain real implementations and failure modes are understood.

---

## AWS Integration

| Service | Adapter | Local Dev |
| --------- | --------- | ----------- |
| Secrets Manager | `AwsSecretsManagerAdapter` | LocalStack (docker-compose) |

All AWS access is gated by `@ConditionalOnProperty(name = "aws.region")`. Only the `dev` profile sets `aws.region` (pointing to LocalStack). Mock adapters substitute in test profile. **Zero AWS costs.**

SNS and SQS dependencies were removed; no event infrastructure exists yet.

---

## Monitoring & Observability

| Endpoint | Purpose |
| ---------- | --------- |
| `/actuator/health/liveness` | Container liveness probe |
| `/actuator/health/readiness` | Container readiness probe |
| `/actuator/metrics` | Micrometer metrics |
| `/actuator/prometheus` | Prometheus scrape endpoint |
| `/actuator/info` | Application info |
| `/swagger-ui.html` | OpenAPI 3 docs (SpringDoc 2.6.0) |

Actuator runs on the application port in dev, isolated on port 9090 in staging/prod.

`RequestMetricsFilter` records `http.server.requests` timer with tags: method, URI (normalized, UUIDs and numeric path segments replaced), status.

---

## Docker

### 3-Stage Build

```text
Stage 1: maven:3-eclipse-temurin-21  → Full Maven build + test
Stage 2: eclipse-temurin:21-jdk      → jlink custom JRE (~80MB, JVM modules only)
Stage 3: alpine:3.21                 → Runtime (non-root user, ZGC, MaxRAMPercentage=75%)
```

### docker-compose

- **PostgreSQL 16** (Alpine), port 5432, hardcoded dev credentials (no .env needed)
- **LocalStack 3**, port 4566, Secrets Manager service

Run with: `docker-compose up -d`

### Health Check

Container health check uses `wget` against `/actuator/health/liveness` (30s interval, 3 retries).

---

## CI/CD Pipeline

5 gates in `.github/workflows/quality-gates.yml`:

| Gate | What It Does |
| ------ | ------------- |
| Build | Maven compile, enforcer (Java 21+, Maven 3.8+), license check |
| Test | `mvn test`, 493 tests, JaCoCo coverage >= 90% |
| Quality | Spotless format check, SpotBugs, PMD |
| Security | OWASP dependency-check (CVSS >= 7 fails build) |
| Container | Docker build, Trivy image scan, container smoke test (PostgreSQL) |

---

## Key Dependencies

| Dependency | Version | Purpose |
| ----------- | --------- | --------- |
| Spring Boot | 3.4.13 | Application framework |
| Spring Security | (Boot-managed) | Security layer |
| SpringDoc | 2.6.0 | OpenAPI 3 documentation |
| Flyway | (Boot-managed) | Database migrations |
| Logstash Logback Encoder | 8.1 | Structured JSON logging |
| AWS SDK | 2.41.25 | Secrets Manager client |
| Testcontainers | 1.21.4 | PostgreSQL integration tests |
| ArchUnit | 1.4.1 | Architecture rule enforcement |
| JaCoCo | (plugin) | Coverage enforcement |
| Spotless | 3.2.1 | Code formatting (google-java-format 1.34.1) |
| SpotBugs | (plugin) | Static bug analysis |
| PMD | (plugin) | Code quality rules |

SpringDoc pinned at 2.6.0. Version 2.8.x pulls Spring 6.3.x transitive dependencies incompatible with Boot 3.4.13 enforcer rules.

---

## Pending Decisions

| ADR | Topic | Status |
| ----- | ------- | -------- |
| ADR-001 | Single vs multi-module Maven | Proposed |
| ADR-002 | Exception vs Result error handling | **Decided** (exceptions) |
| ADR-003 | Anemic vs Rich domain model | Proposed |
| ADR-004 | REST vs event-driven scope | Proposed |
| ADR-005 | Authentication strategy | Proposed |

---

## What's Not Here Yet

- REST controllers / API endpoints
- Domain entities (Customer, Application, Document)
- Application services / use cases
- JPA repositories
- Database schema beyond audit_log
- Business validation rules
- Workflow / state machine
- Real AWS adapters beyond SecretsClient
- Authentication provider integration (deny-by-default is in place; authentication strategy pending ADR-005)
- Resilience library (circuit breakers, retry policies; add when real adapters exist and failure modes are understood)

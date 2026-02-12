# Technical Overview — Customer Onboarding Backend

This document describes the pre-spec foundation for the customer onboarding backend. It covers architecture, component inventory, request lifecycle, infrastructure patterns, and how to get started.

---

## 1. Architecture

The codebase follows hexagonal architecture (ports and adapters). The core idea: business logic at the centre, infrastructure at the edges, and interfaces (ports) between them. No layer knows about layers further out.

```
┌──────────────────────────────────────────────────────────┐
│                      Infrastructure                       │
│                                                           │
│  ┌─────────────┐  ┌─────────────┐  ┌──────────────────┐  │
│  │  Web Layer   │  │   Config    │  │  Mock Adapters   │  │
│  │  (Filters,   │  │  (Security, │  │  (DHA, CIF, S3,  │  │
│  │   Handlers)  │  │   CORS,     │  │   Rekognition,   │  │
│  │             │  │   Clients)  │  │   Notifications) │  │
│  └──────┬──────┘  └─────────────┘  └────────┬─────────┘  │
│         │                                    │            │
│  ───────┼────────────────────────────────────┼─────────── │
│         │         Application Layer          │            │
│         │                                    │            │
│         │    ┌──────────────────────────┐    │            │
│         │    │    Outbound Ports         │    │            │
│         └───▶│    (8 interfaces)        │◀───┘            │
│              │    e.g. IdentityVerify,   │                 │
│              │    DocumentStorage,       │                 │
│              │    BiometricVerify...     │                 │
│              └────────────┬─────────────┘                 │
│                           │                               │
│  ─────────────────────────┼────────────────────────────── │
│                    Domain Layer                            │
│                                                           │
│              ┌────────────┴─────────────┐                 │
│              │  BaseEntity              │                 │
│              │  SoftDeletable           │                 │
│              │  DomainException         │                 │
│              │  EntityNotFoundException │                 │
│              └──────────────────────────┘                 │
└──────────────────────────────────────────────────────────┘
```

**Enforcement**: 18 ArchUnit rules run on every build to prevent layer violations. The domain layer cannot import Spring. The application layer cannot import infrastructure. Port interfaces cannot carry Spring annotations. Configuration classes must live in `infrastructure.config`. This is not convention — it is tested.

---

## 2. Package Map

```
com.acmebank.onboarding
├── api/                          # API contracts (response wrappers, versioning)
│   ├── ApiResponse<T>            # Generic success/error envelope
│   ├── PagedResponse<T>          # Pagination wrapper (decoupled from Spring Data Page)
│   ├── ApiVersion                # Annotation: @ApiVersion(1)
│   └── ApiVersionRequestMappingHandler  # Prepends /api/v{n} to controllers
│
├── application/
│   └── port/out/                 # Outbound port interfaces (contracts)
│       ├── BiometricVerification # Face match, liveness, detection
│       ├── CustomerInformationService  # CIF lookups
│       ├── DocumentStorage       # S3 upload/download/presign
│       ├── IdempotencyStore      # Duplicate request guard
│       ├── IdentityVerification  # DHA identity check
│       ├── NotificationService   # Email + SMS dispatch
│       ├── SecretsClient         # Secrets Manager abstraction
│       └── VirusScanner          # File scanning (ClamAV/GuardDuty)
│
├── domain/
│   ├── exception/                # Domain-level exceptions
│   │   ├── DomainException       # Base (with errorCode)
│   │   └── EntityNotFoundException
│   └── model/                    # Shared domain primitives
│       ├── BaseEntity            # UUID, version, audit fields
│       └── SoftDeletable         # deletedAt/deletedBy interface
│
├── infrastructure/
│   ├── adapter/mock/             # Mock implementations (7 adapters)
│   ├── config/                   # Spring configuration (13 classes)
│   ├── logging/                  # PiiMaskingConverter
│   ├── security/                 # AwsSecretsManagerAdapter
│   ├── validation/               # SA ID + Phone validators
│   └── web/                      # Filters + exception handler
│       ├── CorrelationIdFilter
│       ├── IdempotencyFilter
│       ├── RequestResponseLoggingFilter
│       └── exception/
│           └── ApiExceptionHandler
│
└── security/                     # Auth context (framework-independent)
    ├── AuthenticationContext      # Record: userId, roles, permissions
    └── SecurityContextHolder     # ThreadLocal holder
```

**48** production files. **45** test files. Every production class has a corresponding test.

---

## 3. Request Lifecycle

When an HTTP request arrives, it passes through the following layers:

```
Client Request
      │
      ▼
┌─────────────────────────┐
│  SecurityHeadersConfig  │  ← OWASP headers injected (X-Content-Type-Options,
│  (Spring Security       │     X-Frame-Options, Strict-Transport-Security)
│   filter chain)         │     CORS policy applied per profile
└────────┬────────────────┘
         ▼
┌─────────────────────────┐
│  CorrelationIdFilter    │  ← Reads X-Correlation-ID header (or generates UUID)
│                         │     Sets MDC for structured log correlation
└────────┬────────────────┘
         ▼
┌─────────────────────────┐
│  IdempotencyFilter      │  ← For POST/PUT/PATCH: checks Idempotency-Key
│                         │     If duplicate → returns cached response (HTTP 200)
│                         │     If new → processes and caches response
└────────┬────────────────┘
         ▼
┌─────────────────────────┐
│  RequestResponseLogging │  ← Logs method, URI, status, duration at DEBUG
│  Filter                 │     PII automatically masked in log output
└────────┬────────────────┘
         ▼
┌─────────────────────────┐
│  @RestController        │  ← (Not yet created — Day 1)
│  Uses @ApiVersion(1)    │     Auto-mapped to /api/v1/...
└────────┬────────────────┘
         ▼
┌─────────────────────────┐
│  @Service / Use Case    │  ← (Not yet created — Day 1)
│                         │     Injects port interfaces
└────────┬────────────────┘
         ▼
┌─────────────────────────┐
│  Port Interface         │  ← IdentityVerification, DocumentStorage, etc.
│  (application/port/out) │     Pure Java — no Spring, no AWS SDK
└────────┬────────────────┘
         ▼
┌─────────────────────────┐
│  Adapter                │  ← MockIdentityVerificationAdapter (dev)
│  (infrastructure/       │     Real AWS adapter (prod) — not yet created
│   adapter/mock)         │
└─────────────────────────┘
```

**On Day 1**, the team adds a controller and a service. Everything above and below them — filters, error handling, port interfaces, mock adapters — is already working.

---

## 4. Cross-Cutting Concerns

### Correlation IDs

Every request gets a correlation ID (`X-Correlation-ID` header or generated UUID). It is injected into the MDC and appears in every log line. Outbound HTTP calls via `HttpClientConfig` propagate it automatically.

### Idempotency

POST, PUT, and PATCH requests can carry an `Idempotency-Key` header. The `IdempotencyFilter` checks the key against an `IdempotencyStore` (currently in-memory via mock adapter). Duplicate keys return the cached response without re-executing the request. This is non-negotiable for banking — a network retry must not create duplicate transactions.

### PII Masking

The `PiiMaskingConverter` is a Logback converter that redacts:
- SA ID numbers (13-digit patterns → `******`)
- Phone numbers (10+ digit patterns → `***-****`)
- Email addresses (`user@domain.com` → `u***@domain.com`)

This runs on **every log line** at the Logback level — before output reaches any sink. Defence-in-depth against POPIA violations in log storage.

### Exception Handling

`ApiExceptionHandler` is a `@RestControllerAdvice` that:
- Translates `DomainException` subtypes into structured JSON error responses
- Includes the correlation ID in every error response
- Never exposes stack traces to clients
- Maps to appropriate HTTP status codes (400 for validation, 404 for not found, 500 for unexpected)

---

## 5. External Integrations

Each external system is represented by a port interface (in `application/port/out`) and a mock adapter (in `infrastructure/adapter/mock`). The port is pure Java — no Spring annotations, no AWS SDK types. The adapter implements the port and is annotated `@Component` with a `@ConditionalOnProperty` or profile guard.

| Port Interface | Purpose | Mock Adapter Behaviour |
|---------------|---------|----------------------|
| `IdentityVerification` | DHA national population register lookup | Returns VERIFIED for valid IDs, NOT_FOUND otherwise |
| `BiometricVerification` | Face match + liveness via Rekognition | Returns 95% confidence match |
| `DocumentStorage` | S3 upload/download/presigned URLs | In-memory `ConcurrentHashMap` |
| `CustomerInformationService` | CIF master record lookup | Returns sample customer data |
| `NotificationService` | Email + SMS via SNS | Logs the notification |
| `VirusScanner` | File scanning before storage | Returns CLEAN (detects EICAR test pattern) |
| `IdempotencyStore` | Request deduplication store | In-memory `ConcurrentHashMap` |
| `SecretsClient` | AWS Secrets Manager abstraction | Real adapter exists with local cache (10 min TTL) |

**What this means in practice**: A developer writes a service that injects `IdentityVerification`. During local development, the mock adapter responds instantly with sensible data. In production, the real adapter calls DHA through the circuit breaker. The service code is identical in both environments.

---

## 6. Database Foundation

### BaseEntity

All JPA entities extend `BaseEntity`, which provides:

- **`id`**: UUID primary key (no sequence contention, better distribution)
- **`version`**: `@Version` for optimistic locking (concurrent updates throw `OptimisticLockException` instead of silently overwriting)
- **`createdDate` / `lastModifiedDate`**: Timestamps via JPA Auditing (`@CreatedDate` / `@LastModifiedDate`)
- **`createdBy` / `lastModifiedBy`**: User tracking via JPA Auditing (`@CreatedBy` / `@LastModifiedBy`); defaults to "system" until ADR-005 wires authentication

### SoftDeletable

Interface adding `deletedAt` and `deletedBy` fields. Entities implementing this are never physically deleted — they are marked as deleted. This supports FICA/POPIA audit requirements: regulators can ask "show me what was deleted and when."

### Flyway Migration

One migration exists: `V001__create_audit_log.sql`. This creates the `audit_log` table for compliance tracking:

- `table_name`, `record_id`, `action` (INSERT/UPDATE/DELETE/SOFT_DELETE)
- `changes` (JSONB diff — before/after values)
- `user_id`, `ip_address`, `created_at`
- Indexed by table+record, user, timestamp, and action type

**Schema design waits for the spec.** The team will add domain-specific migrations (V002, V003, ...) as entities are defined.

---

## 7. Security

### HTTP Headers (SecurityHeadersConfig)

Applied by the Spring Security filter chain on every response:

| Header | Value | Purpose |
|--------|-------|---------|
| `X-Content-Type-Options` | `nosniff` | Prevent MIME-type sniffing |
| `X-Frame-Options` | `DENY` | Prevent clickjacking |
| `Strict-Transport-Security` | `max-age=31536000; includeSubDomains` | Force HTTPS |
| `X-XSS-Protection` | `0` (modern approach) | Defer to browser's built-in XSS filter |
| `Content-Security-Policy` | `default-src 'self'` | Restrict resource loading |
| `Referrer-Policy` | `strict-origin-when-cross-origin` | Limit referrer leakage |
| `Permissions-Policy` | `geolocation=(), camera=()` | Disable unnecessary browser APIs |

### CORS (CorsProperties)

Environment-specific CORS configuration bound via `@ConfigurationProperties`:

- **Dev**: `localhost:3000`, all methods
- **Staging**: Staging domain, restricted methods
- **Prod**: Production domain only, restricted methods, 1-hour max age

### Authentication (Placeholder)

`WebSecurityConfig` permits all requests. Authentication strategy depends on ADR-005 (JWT vs session vs identity provider). `AuthenticationContext` and `SecurityContextHolder` are ready to wire in — the auth record holds `userId`, `roles`, and `permissions` without coupling to Spring Security.

---

## 8. Resilience

The `application.yml` includes Resilience4j configuration for two profiles:

| Profile | Circuit Breaker | Retry | Rate Limiter | Bulkhead |
|---------|----------------|-------|-------------|----------|
| **default** | 50% failure, 30s open wait, 10-call window | 3 attempts, 1s backoff ×2 | 50 req/s | 25 concurrent |
| **unreliable-provider** | 30% failure, 60s open wait, slow-call detection (3s) | 5 attempts, 2s backoff ×3 | (default) | 10 concurrent |
| **file-upload** | — | — | 10 req/min | — |

`ResilienceConfig` logs circuit breaker state transitions at WARN level. When the DHA adapter is implemented, annotating it with `@CircuitBreaker(name = "unreliable-provider")` activates the full resilience stack without additional code.

---

## 9. Observability

### Structured Logging

All logs are JSON-formatted via Logback with `logstash-logback-encoder`. Every line includes:
- Timestamp, level, logger, message
- Correlation ID (from MDC)
- Thread name
- PII-masked message

Profile-specific configuration:
- **Dev**: Console output, DEBUG level, human-readable format
- **Staging/Prod**: Rolling file appender, JSON format, INFO level, 100MB per file, 30-day retention

### Metrics

Spring Boot Actuator exposes:
- `/actuator/health` — Liveness and readiness probes for Kubernetes
- `/actuator/metrics` — JVM, HTTP, and Hikari pool metrics
- `/actuator/prometheus` — Prometheus scrape endpoint
- `/actuator/info` — Application metadata

### Health Probes

The Dockerfile includes a health check: `curl -f http://localhost:8080/actuator/health/liveness`. Kubernetes can use the same endpoints for liveness and readiness probes.

---

## 10. CI/CD Pipeline

Four quality gates run on every push to `main`/`develop` and every pull request:

```
Push / PR
    │
    ▼
┌──────────────┐
│  Gate 1:     │  mvn clean compile
│  Build       │  Spotless formatting check
│              │  License compliance
└──────┬───────┘
       │
       ▼
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│  Gate 2:     │  │  Gate 3:     │  │  Gate 4:     │
│  Test        │  │  Quality     │  │  Security    │
│              │  │              │  │              │
│  Unit tests  │  │  SpotBugs    │  │  Gitleaks    │
│  JaCoCo 80%  │  │  PMD         │  │  Trivy       │
└──────┬───────┘  └──────┬───────┘  └──────┬───────┘
       │                 │                 │
       └────────────┬────┘─────────────────┘
                    ▼
            ┌──────────────┐
            │  Summary     │  Fails if any gate failed
            └──────────────┘
```

**Trivy** scans the Dockerfile for container vulnerabilities (HIGH/CRITICAL = fail) and dependencies for known CVEs (HIGH/CRITICAL = warn).

**JaCoCo** enforces 80% line coverage. No exceptions.

---

## 11. Local Development

### Setup

```bash
# Start PostgreSQL + LocalStack
docker compose up -d

# Run the application (dev profile activates automatically)
./mvnw spring-boot:run

# Or in your IDE: run CustomerOnboardingApplication.java
# Access Swagger UI: http://localhost:8080/swagger-ui.html
```

No AWS credentials needed. No VPN. No shared database. Everything runs locally.

### What the mock adapters give you

During local development, every external integration returns consistent, fast responses:

- DHA identity check → VERIFIED (instant, no network call)
- Document upload → stored in memory (no S3 bucket needed)
- Virus scan → CLEAN (no ClamAV needed)
- Notifications → logged to console

When you need a real integration, replace the mock with a real adapter. The port interface is the contract — the service code doesn't change.

### Database admin (optional)

```bash
docker compose --profile tools up -d  # Starts pgAdmin on port 5050
```

---

## 12. Deferred Decisions (ADRs)

Five Architecture Decision Records are prepared for Day 1 discussion. Each documents the problem, options, trade-offs, and a recommendation — but **no decision has been made**:

| ADR | Decision | Impact |
|-----|----------|--------|
| ADR-001 | Module structure: single module vs multi-module Maven | Project layout, build times, deployment units |
| ADR-002 | Error handling: exceptions vs `Result<T>` | Every method signature in the application layer |
| ADR-003 | Domain model: anemic (DTOs + services) vs rich DDD (behaviour in entities) | Entity design, testing strategy, team familiarity |
| ADR-004 | Sync vs async: REST-only vs event-driven (SNS/SQS) | DHA integration, eventual consistency, complexity |
| ADR-005 | Authentication: JWT vs session vs identity provider | Security filter chain, token validation, user context |

These decisions require business context and team consensus. Making them prematurely would create rework.

---

## 13. SA-Specific Validation

Two custom Jakarta Validation annotations are implemented:

### @SaIdNumber
Validates South African ID number format:
- 13 digits
- Luhn mod-10 check digit verification
- Date of birth extraction (first 6 digits)

Business validation rules (age restrictions, citizenship checks) are deferred to Day 1.

### @SaPhoneNumber
Validates South African phone numbers:
- Local format: 10 digits starting with `0`
- International format: `+27` prefix

---

## 14. Getting Started (For the Team)

### Prerequisites
- Java 21 (Temurin recommended)
- Docker + Docker Compose
- Maven 3.9+ (or use the included `mvnw` wrapper)

### First Day Workflow

1. Clone the repo
2. `docker compose up -d` — starts PostgreSQL and LocalStack
3. Open in IDE, run `CustomerOnboardingApplication.java`
4. Open `http://localhost:8080/swagger-ui.html` — see the OpenAPI docs (empty for now)
5. Run `mvn verify` — see all tests pass, coverage enforced, architecture rules checked
6. Read the 5 ADRs in `docs/adr/` — bring opinions to the team discussion

### Adding the First Feature

```java
// 1. Create a controller (infrastructure/web)
@RestController
@ApiVersion(1)
@RequestMapping("/customers")
public class CustomerController {
    // API versioning auto-maps to /api/v1/customers
    // Errors auto-handled by ApiExceptionHandler
    // Correlation ID auto-set by CorrelationIdFilter
}

// 2. Create a service (application)
@Service
public class VerifyIdentityUseCase {
    private final IdentityVerification identityVerification;

    // Constructor injection — mock adapter injected in dev,
    // real DHA adapter in prod
    public VerifyIdentityUseCase(IdentityVerification identityVerification) {
        this.identityVerification = identityVerification;
    }
}

// 3. Create an entity (domain/model)
@Entity
@Table(name = "customers")
public class Customer extends BaseEntity implements SoftDeletable {
    // UUID PK, optimistic locking, audit timestamps,
    // soft delete — all inherited
}
```

The infrastructure already handles PII masking in logs, correlation ID propagation, idempotent request handling, and OWASP security headers. The developer focuses on business logic.

# Architecture

**Audience**: Tech leads, architects, technical reviewers
**Prerequisite**: [README](../README.md)

---

## Design Principles

### Solve Once, Enforce Always

Every cross-cutting concern in this codebase is solved exactly once and enforced by the build pipeline. Security headers are not optional. PII masking does not depend on code review. Architecture boundaries are not documented guidelines. They are ArchUnit rules that fail the build on violation.

This eliminates the most common failure mode in multi-developer projects: inconsistency. When four developers solve error handling independently, you get four error response formats, four logging approaches, and four ways of handling correlation IDs. When the platform solves each concern once, you get one: tested, documented, and unchangeable without deliberate effort.

### Hexagonal Architecture

The codebase uses Ports & Adapters (hexagonal architecture), separating business logic from infrastructure through explicit interfaces. Eighteen ArchUnit rules enforce this on every build. It is not an aspiration; it is a constraint.

Why this matters for customer onboarding:

- **Swappable adapters**: Mock adapters handle all external calls in development. Real adapters (DHA, S3, Rekognition) plug in when their integrations are ready. The domain never knows the difference.
- **Testable without infrastructure**: The full test suite runs with no AWS accounts, no third-party APIs, and no network access. Mock adapters make every path testable.
- **Contained blast radius**: Regulatory changes (FICA amendments, POPIA updates) affect adapters, not business logic. A new DHA API version requires swapping one adapter, not rewriting domain code.
- **Parallel development**: One developer builds registration while another builds document verification. They share port interfaces, not implementations. Merge conflicts stay rare.

### No Speculative Code

Nothing in this repository guesses at business requirements. There are no placeholder entities, no hypothetical API contracts, no "we'll probably need this" modules. Every file solves a real infrastructure concern verified by the test suite.

If a decision requires business input (domain model style, authentication strategy, module structure), it is documented as a pending Architecture Decision Record and left unimplemented. The cost of guessing wrong and refactoring production code with real data is always higher than the cost of waiting for confirmed requirements.

---

## Layers

```text
     ┌─────────────────────────────────────────────────────┐
     │                 Infrastructure Layer                  │
     │                                                       │
     │   Web              Config             Adapters        │
     │   (filters,        (Spring beans,     (mock, AWS)     │
     │    responses,       properties)                       │
     │    controllers)                                       │
     │         │                │                │           │
     ├─────────┴────────────────┴────────────────┴───────────┤
     │                 Application Layer                      │
     │                                                        │
     │   Inbound Ports            Outbound Ports              │
     │   (use case contracts)     (8 service interfaces)      │
     │                                                        │
     ├────────────────────────────────────────────────────────┤
     │                   Domain Layer                         │
     │                                                        │
     │   BaseEntity, SoftDeletable, DomainException           │
     │   (entities, value objects, domain rules, added when ready) │
     │                                                        │
     └────────────────────────────────────────────────────────┘
```

### Dependency Rules

| Rule | Meaning | Why |
| ------ | --------- | ----- |
| Domain → nothing | No Spring, no infrastructure, no application imports | Domain logic is portable to any runtime |
| Application → domain only | Ports reference domain types only | Use cases don't know about Spring or HTTP |
| Infrastructure → both | Adapters implement ports, config creates beans | Framework coupling is confined to one layer |
| No Spring in domain | `@Service`, `@Component`, `@Repository` banned | Domain logic deploys to Lambda, Step Functions, gRPC, or plain tests without changes |
| No Spring in ports | Port interfaces are pure Java | Same contracts work across deployment models |
| Controllers in `web/` only | REST endpoints cannot live elsewhere | Single location for all HTTP concerns |
| No cycles | Between any top-level packages | Clean, predictable dependency graph |

All 18 rules run on every build. Breaking one fails the build. No exemptions.

---

## Request Lifecycle

Every HTTP request passes through the platform's filter chain before reaching application code. A developer writing a new controller inherits all of this automatically. No configuration, no wiring, no boilerplate.

```text
HTTP Request
│
├── WebSecurityConfig
│   ├── Injects OWASP headers (CSP, X-Frame-Options, HSTS, ...)
│   ├── Applies CORS policy (per-profile allowed origins)
│   └── Enforces deny-by-default access control
│
├── CorrelationIdFilter
│   ├── Reads X-Correlation-ID header or generates a UUID
│   ├── Stores in MDC so every subsequent log line includes it
│   └── Echoes back in the response header
│
├── IdempotencyFilter (POST, PUT, PATCH only)
│   ├── Checks Idempotency-Key header against the store
│   ├── Duplicate → returns cached response without reprocessing
│   └── New → processes request, caches response for future replay
│
├── RequestMetricsFilter
│   └── Records http.server.requests timer (method, normalised URI, status)
│
├── RequestResponseLoggingFilter
│   ├── Logs method, URI, status, and duration at DEBUG
│   └── PII automatically masked by PiiMaskingConverter
│
├── Controller (the developer writes this)
│   ├── Validates input with @Valid
│   ├── Delegates to application service
│   └── Returns ApiResponse<T>
│
└── ApiExceptionHandler (if anything throws)
    ├── Maps exception to HTTP status + ErrorResponse JSON
    ├── Includes correlation ID, timestamp, and field-level errors
    └── Stack traces are never exposed to clients
```

This is what "plug and play" means in practice. The developer writes business logic in the controller and service. The platform wraps it in production-grade infrastructure.

---

## Adding a Feature

### What the developer creates

| Artefact | Location | Typical size | Purpose |
| ---------- | ---------- | ------------- | --------- |
| Inbound port | `application/port/in/` | ~5 lines | Use case contract |
| Request/result records | `domain/model/` | ~10 lines each | Typed input and output |
| Application service | `application/service/` | 20–50 lines | Business logic |
| Controller | `infrastructure/web/` | 10–20 lines | HTTP binding |
| Tests | `test/` | ~100 lines | Unit + integration coverage |

### What the platform provides automatically

| Capability | Mechanism | Developer effort |
| ----------- | ----------- | ----------------- |
| Request correlation | CorrelationIdFilter + MDC | None |
| PII masking in logs | PiiMaskingConverter | None |
| Security headers | WebSecurityConfig | None |
| Error responses | ApiExceptionHandler | Throw `DomainException` or subclass |
| Input validation | Jakarta Validation | `@Valid` on parameter |
| SA-specific validation | `@SaIdNumber`, `@SaPhoneNumber` | Annotation on field |
| Request metrics | RequestMetricsFilter | None |
| Idempotency on mutations | IdempotencyFilter | None |
| API versioning | `@ApiVersion` annotation | `@ApiVersion(1)` on controller |
| Response envelopes | `ApiResponse<T>`, `PagedResponse<T>` | `return ApiResponse.ok(data)` |
| Audit logging | AuditLogger | `auditLogger.log(event)` |
| Architecture guardrails | 18 ArchUnit rules | None; violations fail the build |
| Coverage enforcement | JaCoCo ≥ 90% | Write tests; the build enforces the threshold |
| Code formatting | Spotless (google-java-format) | None; applied automatically |

The developer writes the **what**. The platform enforces the **how**.

---

## Integration Points

Eight outbound port interfaces abstract every external dependency. All are pure Java: zero Spring annotations, zero framework imports. This makes them deployable to Lambda, Step Functions, or any other runtime without modification.

| Port | What It Abstracts | Dev / Test | Production |
| ------ | ------------------- | ------------ | ------------ |
| `IdentityVerification` | DHA identity checks | Mock (6 simulated verification outcomes) | Implement when integration is ready |
| `BiometricVerification` | Face matching + liveness detection | Mock | Implement when integration is ready |
| `DocumentStorage` | File upload/download (S3) | Mock (in-memory map) | S3 adapter |
| `CustomerInformationService` | CIF customer lookup | Mock | Implement when integration is ready |
| `NotificationService` | SMS/email dispatch | Mock (logs output) | SNS/SES adapter |
| `VirusScanner` | File malware scanning | Mock (always clean) | Implement when integration is ready |
| `IdempotencyStore` | Request deduplication | Mock (ConcurrentHashMap) | DynamoDB or Redis adapter |
| `SecretsClient` | Credential retrieval | Mock + AwsSecretsManagerAdapter (LocalStack) | AWS Secrets Manager |

When a production adapter is ready, it implements the port interface and registers as a Spring `@Component` with the appropriate `@Profile`. The domain and application layers do not change. No feature code is modified.

---

## Error Model

```text
DomainException (sealed, abstract)       → HTTP 400
└── EntityNotFoundException (final)      → HTTP 404
```

`DomainException` is sealed. Adding a new business exception requires:

1. Creating the exception class extending `DomainException`
2. Adding it to the `permits` clause
3. Adding a handler method in `ApiExceptionHandler`

This prevents uncontrolled exception growth. Every exception type is deliberate and mapped to a specific HTTP response.

All error responses share a consistent JSON structure:

```json
{
  "timestamp": "2026-02-13T12:06:39.298Z",
  "status": 400,
  "error": "Bad Request",
  "message": "SA ID number failed Luhn checksum",
  "path": "/api/v1/registrations",
  "correlationId": "d795f90d-1939-4f55-9dd6-30ee74051fa1",
  "fieldErrors": [
    { "field": "idNumber", "message": "Invalid SA ID number" }
  ]
}
```

Clients integrate against one error format. Developers throw exceptions. The platform handles the mapping.

---

## Security

**Pre-authentication state** (authentication strategy pending ADR-005):

- **Deny-by-default** access control. Only actuator endpoints (health, info, prometheus) are reachable. All other requests receive a 403 with a JSON `ErrorResponse` including correlation ID.
- **OWASP headers** on every response: Content-Security-Policy, X-Frame-Options (DENY), Strict-Transport-Security, X-Content-Type-Options, Referrer-Policy, Permissions-Policy, Cache-Control.
- **CORS** deny-by-default. Each Spring profile explicitly configures which origins are allowed. An empty list means no cross-origin requests accepted.
- **PII protection**: SA ID numbers, phone numbers, and email addresses are redacted at the Logback level by `PiiMaskingConverter`. PII never reaches log storage, regardless of what a developer logs.
- **Audit trail**: `AuditLogger` writes structured events (SUCCESS, FAILURE, DENIED) with action, actor, outcome, and resource metadata.

When the team selects an authentication strategy (ADR-005), the deny-by-default posture means adding authentication opens specific endpoints, rather than the reverse pattern of trying to lock down an open system.

---

## Logging & Observability

All logs are structured JSON via `logstash-logback-encoder`. Every entry includes the correlation ID from MDC. PII is redacted at the Logback level, before any output, meaning redaction is automatic even if a developer accidentally logs sensitive data in plain text.

`AuditLogger` produces structured audit events using Logback `StructuredArguments`. Each event captures: action, actor, outcome (SUCCESS / FAILURE / DENIED), resource type, resource ID, and optional metadata.

`RequestMetricsFilter` records an `http.server.requests` Micrometer timer on every request, tagged with HTTP method, normalised URI (UUIDs and numeric path segments replaced), and response status. Prometheus scrapes metrics from `/actuator/prometheus`.

---

## Deployment

### Environments

| Profile | Database | External Services | CORS Origins | Actuator |
| --------- | ---------- | ------------------- | -------------- | ---------- |
| `dev` | PostgreSQL (Docker) | LocalStack | localhost:3000 | App port |
| `staging` | PostgreSQL (RDS) | Real AWS (af-south-1) | Staging domain | Port 9090 |
| `prod` | PostgreSQL (RDS Multi-AZ) | Real AWS (af-south-1) | acmebankbank.co.za | Port 9090 |
| `test` | H2 (PostgreSQL mode) | Mock adapters only | N/A | App port |

AWS access is gated by `@ConditionalOnProperty(name = "aws.region")`. Only profiles that set `aws.region` load real AWS adapters. Development against LocalStack incurs zero AWS cost.

### Container

3-stage Docker build:

1. **Build**: Full Maven build and tests (`eclipse-temurin:21`)
2. **JRE**: Custom `jlink` runtime with only required JVM modules (~80MB)
3. **Runtime**: Alpine 3.21, non-root user, ZGC garbage collector, 75% max RAM

Container health check hits `/actuator/health/liveness` at 30-second intervals.

### CI/CD Quality Gates

| Gate | What Fails The Build |
| ------ | --------------------- |
| **Build** | Java < 21, Maven < 3.8, banned dependencies, SNAPSHOT deps in release |
| **Test** | Any test failure, line coverage below 90% |
| **Quality** | Formatting violations, SpotBugs findings, PMD rule violations |
| **Security** | Any dependency with CVSS ≥ 7.0 |
| **Container** | Docker build failure, Trivy HIGH/CRITICAL findings, startup smoke test failure |

Every gate must pass. The pipeline does not cherry-pick.

---

## Open Decisions

These decisions are documented as Architecture Decision Records and remain open until requirements dictate the answer.

| ADR | Question | Blocked On |
| ----- | ---------- | ----------- |
| ADR-001 | Single-module vs multi-module Maven | Domain complexity, depends on requirements |
| ADR-003 | Anemic vs rich domain model | Business rule complexity |
| ADR-004 | REST-only vs event-driven architecture | Async use case identification |
| ADR-005 | Authentication (JWT / IDP / hybrid) | AcmeBank identity provider landscape |

ADR-002 (error handling) is the only decided ADR: sealed exception hierarchy with `ApiExceptionHandler`. The decision is documented with trade-offs and rationale.

---

*For the complete technical inventory, every file, dependency, and configuration parameter, see [Technical Overview](TECHNICAL_OVERVIEW.md).*

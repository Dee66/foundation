# Architecture Overview

**Audience**: Tech leads, senior developers  
**Last updated**: 2026-02-12  
**Build status**: 408 tests passing, all static analysis clean

---

## Architecture Style: Hexagonal (Ports & Adapters)

The codebase enforces a hexagonal architecture via 18 ArchUnit rules that run on every build. Violations fail the build.

```
┌──────────────────────────────────────────────────────┐
│                    Infrastructure                     │
│  ┌──────────────┐  ┌───────────┐  ┌───────────────┐ │
│  │  Web Layer   │  │  Config   │  │  Adapters     │ │
│  │  (filters,   │  │  (Spring  │  │  (mock, AWS,  │ │
│  │   exception) │  │   beans)  │  │   event)      │ │
│  └──────┬───────┘  └─────┬─────┘  └───────┬───────┘ │
│         │                │                │          │
│  ┌──────┴────────────────┴────────────────┴───────┐  │
│  │              Application Layer                  │  │
│  │  ┌──────────────┐     ┌──────────────────────┐  │  │
│  │  │  Ports (in)  │     │    Ports (out)        │  │  │
│  │  │  EventHandler│     │    9 port interfaces  │  │  │
│  │  └──────────────┘     └──────────────────────┘  │  │
│  └─────────────────────────┬──────────────────────┘  │
│                            │                          │
│  ┌─────────────────────────┴──────────────────────┐  │
│  │                 Domain Layer                     │  │
│  │  BaseEntity, AggregateRoot, DomainEvent         │  │
│  │  SoftDeletable, 7 exception types               │  │
│  └─────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────┘
```

### Dependency Rules (Enforced by ArchUnit)

| Rule | Enforcement |
|------|------------|
| Domain → nothing | Domain layer has zero Spring, infrastructure, or application imports |
| Application → Domain only | Port interfaces reference domain types only |
| Infrastructure → Application + Domain | Adapters implement ports, config creates beans |
| No Spring in domain | `@Service`, `@Component`, `@Repository` forbidden in domain package |
| No Spring in ports | Application port interfaces are pure Java |
| `@RestController` → `infrastructure.web` only | Controllers can only live in the web package |
| No cyclic dependencies | Between top-level packages |

---

## Package Map

```
com.acmebank.onboarding/
├── api/                          # API versioning, response wrappers
│   ├── ApiVersion.java           # @ApiVersion(1) annotation
│   ├── ApiVersionRequestMappingHandler.java  # Prefixes /api/v{n}
│   ├── ApiResponse.java          # Standardised JSON wrapper
│   └── PagedResponse.java        # Paginated response wrapper
│
├── application/
│   ├── port/in/                  # Inbound ports (use cases)
│   │   └── EventHandler.java     # Domain event handler interface
│   ├── port/out/                 # Outbound ports (9 interfaces)
│   │   ├── BiometricVerification # Rekognition face matching
│   │   ├── CustomerInformationService  # CIF lookup
│   │   ├── DocumentStorage       # S3 document storage
│   │   ├── EventPublisher        # Domain event publishing
│   │   ├── IdempotencyStore      # Request deduplication
│   │   ├── IdentityVerification  # DHA ID verification
│   │   ├── NotificationService   # SMS/email notifications
│   │   ├── SecretsClient         # Secrets management
│   │   └── VirusScanner          # File scanning
│   └── service/                  # (empty — services come Day 1)
│
├── domain/
│   ├── exception/                # 7 domain exception types
│   │   ├── DomainException       # Base with errorCode
│   │   ├── BusinessRuleViolationException
│   │   ├── DatabaseException     # transient flag for retry
│   │   ├── DuplicateEntityException
│   │   ├── EntityNotFoundException
│   │   ├── IntegrationException  # serviceName + retryable flag
│   │   └── StorageNotFoundException
│   └── model/                    # Domain building blocks
│       ├── BaseEntity            # UUID id, audit fields, optimistic locking
│       ├── AggregateRoot         # Marker superclass (extends BaseEntity)
│       ├── DomainEvent           # Interface: eventId, occurredAt, aggregateId
│       └── SoftDeletable         # deletedAt/deletedBy interface
│
├── infrastructure/
│   ├── adapter/
│   │   ├── event/                # SpringEventPublisherAdapter
│   │   └── mock/                 # 8 mock adapters (dev profile)
│   ├── config/                   # 16 Spring configuration classes
│   ├── logging/                  # PiiMaskingConverter
│   ├── persistence/              # (empty — JPA repos come Day 1)
│   ├── security/                 # AwsSecretsManagerAdapter
│   ├── validation/               # 4 custom Jakarta validators
│   │   └── group/                # Validation groups (Create, Update, Consent)
│   └── web/
│       ├── CorrelationIdFilter   # UUID per request, MDC propagation
│       ├── IdempotencyFilter     # POST/PUT/PATCH dedup via header
│       ├── RequestResponseLoggingFilter  # Structured access logging
│       └── exception/
│           └── ApiExceptionHandler  # @ControllerAdvice, 15+ exception types
│
└── security/                     # Auth context abstractions
    ├── AuthenticationContext
    └── SecurityContextHolder
```

---

## Cross-Cutting Concerns

### Request Pipeline

Every HTTP request flows through:

1. **CorrelationIdFilter** — generates/extracts `X-Correlation-ID`, stores in MDC
2. **RequestResponseLoggingFilter** — structured log: method, URI, status, duration
3. **IdempotencyFilter** — for POST/PUT/PATCH: checks `Idempotency-Key` header
4. **Spring Security** — authentication/authorization (currently permit-all)
5. **Controller** — (none exist yet)
6. **ApiExceptionHandler** — catches all exceptions, returns standardised `ErrorResponse`

### Error Handling

`ApiExceptionHandler` maps 15+ exception types to HTTP status codes:

| Exception | HTTP Status | Notes |
|-----------|------------|-------|
| `EntityNotFoundException` | 404 | |
| `DuplicateEntityException` | 409 | |
| `BusinessRuleViolationException` | 422 | |
| `IntegrationException` | 502 / 503 | Based on `retryable` flag |
| `DatabaseException` | 500 / 503 | Based on `transient` flag |
| `StorageNotFoundException` | 404 | PII-masked key in message |
| `MethodArgumentNotValid` | 400 | Field-level error details |
| `ConstraintViolation` | 400 | |
| `AuthenticationException` | 401 | |
| `AccessDeniedException` | 403 | |

All error responses include correlation ID and timestamp.

### Logging

- **Format**: Logback with `PiiMaskingConverter` — masks South African ID numbers, phone numbers, emails in log output
- **MDC fields**: `correlationId` propagated across all log entries for request tracing
- **Structured logging**: JSON format available via `logstash-logback-encoder` (configurable per profile)

### Resilience

Pre-configured via Resilience4j in `application.yml`:

| Pattern | Config Name | Settings |
|---------|------------|----------|
| Circuit Breaker | `default` | 50% failure rate, 10s wait, 10 calls window |
| Circuit Breaker | `unreliable-provider` | 30% failure rate, 30s wait, 20 calls window |
| Retry | `default` | 3 attempts, 500ms wait, exponential backoff |
| Retry | `unreliable-provider` | 5 attempts, 1s wait, exponential backoff |
| Time Limiter | `default` | 5s timeout |
| Bulkhead | `default` | 25 concurrent calls, 500ms wait |
| Rate Limiter | `default` | 100/s limit, 500ms timeout |

### Monitoring

- **Health**: `/actuator/health` with liveness/readiness probes for Kubernetes
- **Metrics**: `/actuator/metrics` + `/actuator/prometheus` (Micrometer)
- **Custom health indicators**: External service connectivity checks via `ExternalServiceHealthIndicator`
- **API docs**: `/swagger-ui.html` (SpringDoc/OpenAPI 3)

---

## Outbound Port Interfaces (9 Ports)

These define the "sockets" where external integrations plug in. All have mock implementations for local development.

| Port Interface | Mock Adapter | Purpose |
|---------------|-------------|---------|
| `DocumentStorage` | `MockDocumentStorageAdapter` | S3 file upload/download |
| `BiometricVerification` | `MockBiometricVerificationAdapter` | Rekognition face matching |
| `IdentityVerification` | `MockIdentityVerificationAdapter` | DHA ID number validation |
| `CustomerInformationService` | `MockCustomerInformationServiceAdapter` | CIF customer lookup |
| `NotificationService` | `MockNotificationServiceAdapter` | SMS/email sending |
| `VirusScanner` | `MockVirusScannerAdapter` | File malware scanning |
| `EventPublisher` | `MockEventPublisherAdapter` | Domain event broadcasting |
| `SecretsClient` | `MockSecretsClientAdapter` | AWS Secrets Manager |
| `IdempotencyStore` | `MockIdempotencyStoreAdapter` | Request deduplication |

---

## Database

- **Engine**: PostgreSQL (H2 for tests in PostgreSQL compatibility mode)
- **Migration**: Flyway (6 migrations: V001–V004 create infrastructure tables, V005–V006 drop scaffolding tables)
- **Entity base**: `BaseEntity` provides UUID id, `createdAt`, `updatedAt`, `createdBy`, `updatedBy`, `version` (optimistic locking)
- **Soft deletes**: `SoftDeletable` interface with `deletedAt`/`deletedBy` + Hibernate `@SQLRestriction`
- **Connection pool**: HikariCP (Spring Boot default)
- **Schema**: No business tables exist yet. Tables will be created via new Flyway migrations when the domain model is defined.

---

## Validation Framework

Four custom Jakarta Bean Validation annotations, ready for use in future request DTOs:

| Annotation | Validates | Format |
|-----------|-----------|--------|
| `@SaIdNumber` | South African ID number | 13-digit, valid checksum (Luhn) |
| `@SaPhoneNumber` | SA phone number | +27/0 prefix, 10-12 digits |
| `@Base64Image` | Base64-encoded image | Valid base64, JPEG/PNG header |
| `@DocumentReference` | Document reference | Valid UUID format |

Validation groups (`CreateGroup`, `UpdateGroup`, `ConsentGroup`) enable different validation rules per use case.

---

## Spring Profiles

| Profile | Purpose | Database | AWS |
|---------|---------|----------|-----|
| `dev` | Local development | PostgreSQL (Docker) | LocalStack |
| `staging` | Pre-production | PostgreSQL (RDS) | Real AWS |
| `prod` | Production | PostgreSQL (RDS) | Real AWS |
| `test` | Automated tests | H2 in-memory | Mock adapters |

---

## AWS Integration Points

| Service | Purpose | Region | Local Dev |
|---------|---------|--------|-----------|
| S3 | Document storage | af-south-1 | LocalStack |
| Rekognition | Face matching | af-south-1 | Mock adapter |
| SNS | Event publishing | af-south-1 | LocalStack |
| SQS | Event consumption | af-south-1 | LocalStack |
| Secrets Manager | Credential storage | af-south-1 | Mock adapter |

---

## Build Pipeline

```
mvn clean verify
├── enforcer          # Java 21+, Maven 3.8+, no banned deps
├── license           # Dependency license whitelist check
├── compile           # javac with -parameters
├── test (surefire)   # 408 unit + integration tests
├── jacoco            # Code coverage ≥ 50% (target: 80%)
├── spotless          # Code formatting (google-java-format compatible)
├── spotbugs          # Static bug detection (max effort, low threshold)
├── pmd               # Best practices + error-prone rules
└── package           # Fat JAR (~82MB)
```

---

## Pending Architectural Decisions

| ADR | Question | Status | Impact |
|-----|----------|--------|--------|
| ADR-001 | Single vs multi-module Maven? | Proposed | Package organisation |
| ADR-002 | Exceptions vs Result monad? | Proposed | All error handling patterns |
| ADR-003 | Anemic vs Rich DDD? | Proposed | How entities behave |
| ADR-004 | REST vs events? | Proposed | Inter-service communication |
| ADR-005 | JWT vs session vs IDP? | Proposed | Authentication flow |

All ADRs are documented in `docs/adr/` with options, trade-offs, and evaluation criteria. None are decided — they require team input after the requirements specification.

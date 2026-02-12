# Mental Model — Acmebank Customer Onboarding Backend

**Last verified against codebase:** 2026-02-12

## What This Is
Pre-specification scaffolding for a banking customer onboarding system. Infrastructure-only Java code that a 4-dev team can extend when requirements arrive (expected: Monday 2026-02-16).

## Build Status
- **408 tests, 0 failures** — `mvn clean verify` passes clean (BUILD SUCCESS)
- **72 production classes**, 51 test source files
- Java 21 (Temurin 21.0.10), Maven 3.9.12, Spring Boot 3.4.2
- Static analysis clean: SpotBugs, PMD, Spotless all pass

## Simplification Audit (2026-02-12)
Removed 36 files (20 production, 16 test) that assumed business requirements before spec:
- **TestEntity vertical slice**: TestEntity, TestEntityRepository, TestEntityService, TestEntityController, JpaTestEntityRepository + all tests
- **Transactional outbox**: OutboxEvent, OutboxEventRepository, OutboxPoller, OutboxCleanupJob + tests (deferred to ADR-004)
- **Result monad**: Result<T> sealed interface + tests (deferred to ADR-002)
- **Document domain objects**: DocumentMetadata, DocumentReference + tests
- **File validation chain**: FileValidator, FileSizeValidator, ContentTypeValidator, VirusScanValidator, FileValidationChain + tests
- **Other**: StorageQuotaExceededException, @Aggregate annotation, SchedulingConfig + tests
- **Preserved**: `speculative-patterns` git branch (534 tests, 93 production classes)

## Package Structure
```
com.acmebank.onboarding
├── api/                          # API versioning, ApiResponse<T>, PagedResponse<T>
├── application/
│   ├── port/in/                  # Inbound ports (EventHandler)
│   ├── port/out/                 # Outbound ports (9 interfaces)
│   └── service/                  # (empty — services come Day 1)
├── domain/
│   ├── exception/                # Domain exception hierarchy (7 classes)
│   └── model/                    # BaseEntity, AggregateRoot, DomainEvent, SoftDeletable
├── security/                     # AuthenticationContext, SecurityContextHolder
└── infrastructure/
    ├── adapter/event/            # Spring ApplicationEvent bridge
    ├── adapter/mock/             # 8 dev-profile mock adapters
    ├── config/                   # 15 Spring config classes
    ├── logging/                  # PII masking
    ├── persistence/              # (empty — JPA repos come Day 1)
    ├── security/                 # AWS Secrets adapter
    ├── validation/               # 4 custom validators, 3 validation groups
    └── web/                      # Filters (Correlation, Idempotency, Logging), exception handler
```

## File Inventory

### API Layer (api/) — 4
| Class | Type | Purpose |
|-------|------|---------|
| ApiVersion | Annotation + Handler | URL-based API versioning (/api/v{n}/) |
| ApiVersionRequestMappingHandler | Handler | Processes @ApiVersion annotation on controllers |
| ApiResponse<T> | Record | Standard response envelope (success, error, metadata, correlationId) |
| PagedResponse<T> | Record | Generic pagination wrapper with from(Page<T>) + of() + empty() |

### Outbound Ports (application/port/out/) — 9
| Port | Mock Adapter |
|------|-------------|
| BiometricVerification | MockBiometricVerificationAdapter |
| CustomerInformationService | MockCustomerInformationServiceAdapter |
| DocumentStorage | MockDocumentStorageAdapter |
| EventPublisher | MockEventPublisherAdapter + SpringEventPublisherAdapter |
| IdempotencyStore | MockIdempotencyStoreAdapter |
| IdentityVerification | MockIdentityVerificationAdapter |
| NotificationService | MockNotificationServiceAdapter |
| SecretsClient | AwsSecretsManagerAdapter |
| VirusScanner | MockVirusScannerAdapter |

### Inbound Ports (application/port/in/) — 1
| Port | Purpose |
|------|---------|
| EventHandler | handle(DomainEvent), supportedEventType(), canHandle(String) |

### Domain Model (domain/model/) — 4 + package-info
| Class | Type | Purpose |
|-------|------|---------|
| AggregateRoot | Abstract class | Marker superclass extending BaseEntity (event methods removed — deferred to ADR-004) |
| BaseEntity | Abstract class | UUID PK, optimistic locking (@Version), audit fields (created/updatedAt/By) |
| DomainEvent | Interface | eventId, occurredAt, aggregateId contract |
| SoftDeletable | Interface | deletedAt/deletedBy soft delete marker + isDeleted() default |

### Domain Exceptions (domain/exception/) — 7
| Exception | Error Code | HTTP Status |
|-----------|-----------|-------------|
| DomainException | (base class) | — |
| BusinessRuleViolationException | BUSINESS_RULE_VIOLATION | 422 |
| DatabaseException | DATABASE_ERROR | 500/503 (transient=503) |
| DuplicateEntityException | DUPLICATE_ENTITY | 409 |
| EntityNotFoundException | ENTITY_NOT_FOUND | 404 |
| IntegrationException | INTEGRATION_ERROR | 502/503 (retryable=503) |
| StorageNotFoundException | STORAGE_NOT_FOUND | 404 |

### Security Package (security/) — 2
| Class | Type | Purpose |
|-------|------|---------|
| AuthenticationContext | Record | Immutable user context: userId, displayName, roles, permissions, authenticatedAt |
| SecurityContextHolder | Utility | ThreadLocal<AuthenticationContext> holder, defaults to ANONYMOUS |

### Config Classes (infrastructure/config/) — 15
| Class | Purpose |
|-------|---------|
| AwsConfig | SecretsManagerClient + SecretsClient beans (@ConditionalOnProperty aws.region) |
| AwsProperties | @ConfigurationProperties record for aws.region/endpoint |
| EventHandlerRegistry | Auto-discovers EventHandler beans, ConcurrentHashMap routing |
| ExternalServiceHealthIndicator | Generic circuit breaker → health status mapper |
| HealthIndicatorConfig | Registers health indicators for DHA, CIF, biometric services |
| HttpClientConfig | RestClient.Builder with timeouts + correlation ID interceptor |
| HttpClientProperties | @ConfigurationProperties for http.client.* timeouts |
| JpaAuditingConfig | @EnableJpaAuditing with "system" auditor |
| MetricsConfig | TimedAspect bean for @Timed annotation support (Micrometer) |
| OpenApiConfig | API metadata, 3 server defs, Bearer JWT security scheme placeholder |
| ResilienceConfig | CircuitBreaker RegistryEventConsumer — logs state transitions |
| SecurityHeadersConfig | 8 OWASP headers + CORS filter |
| SnsClientConfig | @ConditionalOnProperty(aws.region), SnsClient + LocalStack endpoint override |
| SqsClientConfig | @ConditionalOnProperty(aws.region), SqsClient + LocalStack endpoint override |
| WebMvcConfig | Registers ApiVersionRequestMappingHandler |
| WebSecurityConfig | @EnableWebSecurity, permissive filter chain (pending ADR-005) |

### Mock Adapters (infrastructure/adapter/) — 8 + 1 prod
| Adapter | Package | Profile |
|---------|---------|---------|
| MockBiometricVerificationAdapter | mock/ | dev |
| MockCustomerInformationServiceAdapter | mock/ | dev |
| MockDocumentStorageAdapter | mock/ | dev |
| MockEventPublisherAdapter | mock/ | dev |
| MockIdempotencyStoreAdapter | mock/ | dev |
| MockIdentityVerificationAdapter | mock/ | dev |
| MockNotificationServiceAdapter | mock/ | dev |
| MockVirusScannerAdapter | mock/ | dev |
| SpringEventPublisherAdapter | event/ | !dev |

### Web Layer (infrastructure/web/) — 4
| Class | Purpose |
|-------|---------|
| CorrelationIdFilter | Extracts/generates X-Correlation-ID, stores in MDC |
| IdempotencyFilter | Caches POST/PUT/PATCH responses by Idempotency-Key header |
| RequestResponseLoggingFilter | Structured access logging, PII masking, skips actuator |
| ApiExceptionHandler | @ControllerAdvice mapping 15+ exception types to HTTP status |

### Validators — 4 custom annotations
| Validator | What It Checks |
|-----------|---------------|
| @SaIdNumber | 13 digits + Luhn checksum |
| @SaPhoneNumber | SA phone format (+27/0 prefix) |
| @Base64Image | Valid Base64, image magic bytes |
| @DocumentReference | UUID format |

### Validation Groups — 3
ConsentGroup, CreateGroup, UpdateGroup

### ArchUnit Rules — 18 tests
Layer dependencies (3), Spring isolation (2), naming conventions (3), annotation enforcement (8), cyclic deps (1), package structure (1). One rule (`restController_onlyInWeb`) uses `allowEmptyShould(true)` since no controllers exist.

### Test-Only Files
| File | Package | Purpose |
|------|---------|---------|
| TestEntity.java | test/.../domain/model/ | Package-private entity for BaseEntity/SoftDeletable tests |

## Database Migrations — 6
| Migration | Purpose |
|-----------|---------|
| V001__initial_schema.sql | Baseline |
| V002__create_test_entities_table.sql | Test infrastructure (now dropped by V005) |
| V003__create_audit_log_table.sql | Compliance audit trail |
| V004__create_outbox_events_table.sql | Transactional outbox (now dropped by V006) |
| V005__drop_test_entities_table.sql | Drops test_entities table |
| V006__drop_outbox_events_table.sql | Drops outbox_events table |

## Key Configuration (application.yml)
- **Resilience4j**: `default` + `unreliable-provider` configs for CircuitBreaker, Retry, TimeLimiter, Bulkhead, RateLimiter
- **HTTP Client**: connect=5s, read=10s
- **SpringDoc**: /v3/api-docs, /swagger-ui.html
- **Virtual threads**: enabled
- **JPA**: ddl-auto=validate, batch_size=50, OSIV disabled
- **Flyway**: baseline-on-migrate, classpath:db/migration
- **Actuator**: health (K8s probes), info, metrics, prometheus

## Dependencies (pom.xml)
Spring Boot 3.4.2, PostgreSQL, Flyway, Resilience4j 2.2.0, SpringDoc 2.6.0, AWS SDK (SecretsManager + SNS + SQS) via BOM 2.25.70, Spring Cloud AWS SQS 3.2.1, Logstash-logback 8.0, Micrometer Prometheus, Spring Boot AOP, Spring Boot Security, Spring Boot DevTools, Testcontainers 1.19.7, ArchUnit 1.3.0, H2 (test), Spring Security Test, REST Assured (test), Awaitility (test), JaCoCo, Spotless, SpotBugs, PMD 7.8.0, License plugin.

## What Does NOT Exist Yet
- No domain entities (waiting for spec)
- No REST endpoints (no controllers)
- No application services (application/service/ is empty)
- No JPA repositories (infrastructure/persistence/ is empty)
- No database schema beyond audit_log table (test_entities + outbox_events dropped)
- Spring Security permissive filter chain — no real auth (pending ADR-005)
- No real AWS adapters (mock only, @ConditionalOnProperty guards)
- No business logic of any kind

## Known Issues
- Spotless google-java-format disabled (Java 21 incompatibility)
- JaCoCo threshold at 50% (stepping stone to 80% target)
- @RequestMapping warning in ApiVersionRequestMappingHandler tests (annotation stacking)
- ArchUnit restController_onlyInWeb uses allowEmptyShould(true) — remove when first controller added

## What To Build Next (When Spec Arrives)
1. Resolve ADR-001 through ADR-005 with team
2. Define bounded contexts and domain model
3. Create domain entities, value objects, aggregates
4. Create application services (use cases)
5. Create REST controllers and DTOs
6. Create JPA repositories (persistence adapters)
7. Create real AWS adapters (S3, Rekognition, SNS/SQS)
8. AbstractIntegrationTest base class (Testcontainers PostgreSQL)
9. MDC propagation for virtual threads (TaskDecorator)

## What NOT To Build (Until Spec)
- No more port interfaces — 9 outbound + 1 inbound is enough
- No more mock adapters — 8 covers all ports
- No more domain exceptions — 7 covers all cases
- No more config classes — 15 is enough
- No Terraform/IaC until real AWS deployment needed (zero-cost stance)
- No business domain classes, API endpoints, or database schema

## Design Patterns in Use (8)
Hexagonal Architecture, Observer (DomainEvent), Registry (EventHandlerRegistry), Template Method (BaseEntity), Factory Method (ApiResponse), Repository (outbound ports), Adapter (mock + AWS adapters), Value Object (AuthenticationContext).

## Zero-Cost Guarantee
- All AWS client configs use `@ConditionalOnProperty(name = "aws.region")` — NOT set in any application profile
- Mock adapters (`@Profile("dev")`) handle all external service calls locally
- No Terraform, no real AWS deployment, no cost-incurring operations
- LocalStack for local S3/SQS/SNS/SecretsManager at zero cost

## Documentation
| File | Audience | Content |
|------|----------|---------|
| docs/EXECUTIVE_SUMMARY.md | Management | Status, risks, decisions, technology choices |
| docs/ARCHITECTURE.md | Tech leads | Hexagonal architecture, package map, cross-cutting concerns |
| docs/DEVELOPER_GUIDE.md | Developers | Quick start, conventions, how-to guides |
| docs/mental_model.md | AI agents | This file — single source of truth for codebase state |
| checklist.md | Team | Detailed progress tracking (560/1965 items) |
| docs/adr/ | Team | 5 pending Architecture Decision Records |
| AGENTS.md | AI agents | Decision framework, red flags, safe zones |
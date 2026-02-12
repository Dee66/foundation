# Mental Model — Acmebank Customer Onboarding Backend

**Last verified against codebase:** 2026-02-12

## What This Is
Pre-specification scaffolding for a banking customer onboarding system. Infrastructure-only Java code that a 4-dev team can extend when requirements arrive (expected: Monday 2026-02-16).

## Build Status
- **534 tests, 0 failures** — `mvn test` passes clean (BUILD SUCCESS)
- **93 production classes**, 65 test source files
- Java 21 (Temurin 21.0.10), Maven 3.9.12, Spring Boot 3.4.2

## Package Structure
```
com.acmebank.onboarding
├── api/                          # API versioning, ApiResponse<T>, PagedResponse<T>
├── application/
│   ├── port/in/                  # Inbound ports (FileValidator, EventHandler)
│   ├── port/out/                 # Outbound ports (10 interfaces)
│   └── service/                  # Application services (TestEntityService)
├── domain/
│   ├── exception/                # Domain exception hierarchy (7 classes)
│   └── model/                    # BaseEntity, AggregateRoot, DomainEvent, value objects
├── security/                     # AuthenticationContext, SecurityContextHolder (framework-independent)
└── infrastructure/
    ├── adapter/event/            # Spring ApplicationEvent bridge
    ├── adapter/mock/             # 8 dev-profile mock adapters
    ├── config/                   # 15 Spring config classes
    ├── logging/                  # PII masking
    ├── persistence/              # JPA repos, OutboxEvent, OutboxPoller, OutboxCleanupJob
    ├── security/                 # AWS Secrets adapter
    ├── validation/               # 4 custom validators, 3 groups, file validation chain
    └── web/                      # Filters (Correlation, Idempotency, Logging), controller, exception handler
```

## File Inventory

### Outbound Ports (application/port/out/) — 9
| Port | Methods | Mock Adapter |
|------|---------|-------------|
| BiometricVerification | verifyFaceMatch, detectLiveness, detectFaces | MockBiometricVerificationAdapter |
| CustomerInformationService | findByIdNumber, checkHealth | MockCustomerInformationServiceAdapter |
| DocumentStorage | upload, download, delete, generatePresignedUrl | MockDocumentStorageAdapter |
| EventPublisher | publish, publishAll | MockEventPublisherAdapter + SpringEventPublisherAdapter |
| IdempotencyStore | tryStore, find, updateResponse, deleteExpired | MockIdempotencyStoreAdapter |
| IdentityVerification | verifyIdentity, checkProviderHealth | MockIdentityVerificationAdapter |
| NotificationService | sendEmail(Notification), sendSms(Notification) | MockNotificationServiceAdapter |
| SecretsClient | getSecret, getSecretOrThrow, secretExists | AwsSecretsManagerAdapter |
| VirusScanner | scan | MockVirusScannerAdapter |
| TestEntityRepository | CRUD (DELETE ON DAY 1) | JpaTestEntityRepository |

### Inbound Ports (application/port/in/) — 2
| Port | Methods |
|------|---------|
| FileValidator | validate (+ ValidationResult record; impls: FileSizeValidator, ContentTypeValidator, VirusScanValidator, FileValidationChain) |
| EventHandler | handle(DomainEvent), supportedEventType(), canHandle(String) default method |

### Domain Model (domain/model/) — 9
| Class | Type | Purpose |
|-------|------|----------|
| @Aggregate | Annotation | Marker for DDD aggregate roots |
| AggregateRoot | Abstract class | Extends BaseEntity with domain event registration |
| BaseEntity | Abstract class | UUID PK, optimistic locking, audit fields |
| DomainEvent | Interface | eventId, occurredAt, aggregateId contract |
| DocumentMetadata | Record | File metadata value object |
| DocumentReference | Record | Storage pointer value object |
| Result<T> | Sealed interface | Monadic success/failure (ADR-002 candidate). Success<T> + Failure<T> records. map/flatMap/orElseGet. Java 21 pattern matching. |
| SoftDeletable | Interface | deletedAt soft delete marker |
| TestEntity | Entity | Test infrastructure (DELETE ON DAY 1) |

### Domain Exceptions (domain/exception/) — 7
| Exception | Error Code | HTTP Status |
|-----------|-----------|-------------|
| DomainException | (base class) | — |
| BusinessRuleViolationException | BUSINESS_RULE_VIOLATION | 422 |
| DatabaseException | DATABASE_ERROR | 500/503 (transient=503) |
| DuplicateEntityException | DUPLICATE_ENTITY | 409 |
| EntityNotFoundException | ENTITY_NOT_FOUND | 404 |
| IntegrationException | INTEGRATION_ERROR | 503 |
| StorageNotFoundException | STORAGE_NOT_FOUND | 404 |
| StorageQuotaExceededException | STORAGE_QUOTA_EXCEEDED | 400 |

### Security Package (security/) — 2
| Class | Type | Purpose |
|-------|------|---------|
| AuthenticationContext | Record | Immutable user context: userId, displayName, roles, permissions, authenticatedAt. ANONYMOUS constant. Factory methods: authenticated(), fullyAuthenticated(). Query: hasRole(), hasPermission(), isAuthenticated() |
| SecurityContextHolder | Utility class | ThreadLocal<AuthenticationContext> holder. get() (never null), set(), clear(). Defaults to ANONYMOUS. Framework-independent (no Spring Security dependency). |

### Config Classes (infrastructure/config/) — 16
| Class | Purpose |
|-------|---------|
| AwsConfig | SecretsManagerClient + SecretsClient beans (@ConditionalOnProperty aws.region) |
| AwsProperties | @Validated @ConfigurationProperties record for aws.region/endpoint |
| ExternalServiceHealthIndicator | Generic circuit breaker → health status mapper |
| HealthIndicatorConfig | Registers health indicators for DHA, CIF, biometric services |
| HttpClientConfig | RestClient.Builder with timeouts + correlation ID interceptor |
| HttpClientProperties | @Validated @ConfigurationProperties for http.client.* timeouts |
| JpaAuditingConfig | @EnableJpaAuditing, "system" auditor |
| MetricsConfig | TimedAspect bean for @Timed annotation support (Micrometer) |
| OpenApiConfig | API metadata, 3 server defs, Bearer JWT security scheme placeholder |
| ResilienceConfig | CircuitBreaker RegistryEventConsumer — logs state transitions |
| SchedulingConfig | @EnableScheduling for OutboxPoller + OutboxCleanupJob |
| SecurityHeadersConfig | 8 OWASP headers + CORS filter (configurable origins via cors.allowed-origins, Idempotency-Key in allowed headers) |
| SnsClientConfig | @ConditionalOnProperty(aws.region), SnsClient bean with LocalStack endpoint override |
| SqsClientConfig | @ConditionalOnProperty(aws.region), SqsClient bean with LocalStack endpoint override |
| EventHandlerRegistry | @Component, auto-discovers EventHandler beans, ConcurrentHashMap routing + canHandle() fallback for multi-type handlers, duplicate detection |
| WebMvcConfig | Registers ApiVersionRequestMappingHandler |
| WebSecurityConfig | @EnableWebSecurity, permissive SecurityFilterChain (CSRF disabled, stateless sessions, all requests permitted — pending ADR-005) |

### Mock Adapters (infrastructure/adapter/) — 8 + 1 prod
All mock adapters `@Profile("dev")` — deterministic, logged, no external dependencies.

| Adapter | Package | Behaviour |
|---------|---------|----------|
| MockBiometricVerificationAdapter | mock/ | Always: matched=true, confidence=0.95 |
| MockCustomerInformationServiceAdapter | mock/ | ID ending "1111" = existing customer, else = empty |
| MockDocumentStorageAdapter | mock/ | ConcurrentHashMap in-memory, upload/download/delete |
| MockEventPublisherAdapter | mock/ | Stores events in list for test assertions |
| MockIdempotencyStoreAdapter | mock/ | ConcurrentHashMap idempotency key store |
| MockIdentityVerificationAdapter | mock/ | ID ending "0000" = NOT_FOUND, "9999" = DECEASED, else = VERIFIED |
| MockNotificationServiceAdapter | mock/ | Logs Notification objects, supports templates + simple messages |
| MockVirusScannerAdapter | mock/ | Always clean unless filename contains "eicar" |
| SpringEventPublisherAdapter | event/ | @Profile("!dev") — bridges to Spring ApplicationEventPublisher |

### Web Filters (infrastructure/web/) — 3
| Filter | Order | Purpose |
|--------|-------|---------|
| CorrelationIdFilter | HIGHEST_PRECEDENCE | Extracts/generates X-Correlation-ID, stores in MDC |
| IdempotencyFilter | HIGHEST_PRECEDENCE + 5 | Caches POST/PUT/PATCH responses by Idempotency-Key header |
| RequestResponseLoggingFilter | HIGHEST_PRECEDENCE + 10 | Logs request/response at DEBUG, masks PII, skips actuator |

### File Validation Infrastructure
| Class | Purpose |
|-------|---------|
| FileValidator | Port interface — validate(data, filename, contentType) |
| FileSizeValidator | Rejects files over max size or empty |
| ContentTypeValidator | Rejects disallowed MIME types |
| VirusScanValidator | Delegates to VirusScanner port |
| FileValidationChain | Composite — runs chain, fail-fast |

### Validators — 4 custom annotations
| Validator | What It Checks |
|-----------|---------------|
| @SaIdNumber | 13 digits + Luhn checksum |
| @SaPhoneNumber | SA phone format (+27/0 prefix) |
| @Base64Image | Valid Base64, image magic bytes |
| @DocumentReference | UUID format |

### ArchUnit Rules — 18 tests
Layer dependencies (3), Spring isolation (2), naming conventions (3), annotation enforcement (8: @RestController, @Configuration, @Component, domain no-stereotypes, port no-stereotypes, @Repository, @Service, controllers-no-repos), cyclic deps (1), package structure (1).

## Key Configuration (application.yml)
- **Resilience4j**: `default` (window=10, failure=50%, wait=30s) + `unreliable-provider` (window=5, failure=30%, wait=60s, slow-call thresholds)
- **Retry**: `default` (3 attempts, x2 backoff) + `unreliable-provider` (5 attempts, x3 backoff)
- **TimeLimiter**: `default` (10s) + `unreliable-provider` (15s)
- **Bulkhead**: `default` (25 concurrent, no wait) + `unreliable-provider` (10 concurrent, 500ms wait)
- **RateLimiter**: `default` (50/s) + `file-upload` (10/min, 5s timeout)
- **HTTP Client**: connect=5s, read=10s (configurable via http.client.*)
- **SpringDoc**: /v3/api-docs, /swagger-ui.html
- **Virtual threads**: enabled
- **JPA**: ddl-auto=validate, batch_size=50, OSIV disabled
- **Flyway**: baseline-on-migrate, classpath:db/migration
- **Actuator**: health (show-details=when-authorized, K8s probes), info, metrics, prometheus

## Database Migrations
- V001__initial_schema.sql (baseline)
- V002__create_test_entities_table.sql (test infrastructure — DELETE ON DAY 1)
- V003__create_audit_log_table.sql (compliance audit trail)
- V004__create_outbox_events_table.sql (transactional outbox pattern)

### Persistence Layer
| Class | Purpose |
|-------|---------|
| OutboxEvent | JPA entity for transactional outbox (PENDING → PUBLISHED → cleanup) |
| OutboxEventRepository | Spring Data JPA repository with poller + cleanup queries |
| OutboxPoller | @Scheduled job: polls PENDING events every 5s, batch 50, max 5 retries. No @Transactional (per-event tx deferred to real adapter) |
| OutboxCleanupJob | @Scheduled cron: deletes PUBLISHED events older than 7 days (3AM daily) |
| JpaTestEntityRepository | Test infrastructure (DELETE ON DAY 1) |

## Dependencies (pom.xml)
Spring Boot 3.4.2, PostgreSQL, Flyway, Resilience4j 2.2.0, SpringDoc 2.6.0, AWS SDK (SecretsManager + SNS + SQS) via BOM 2.25.70, Spring Cloud AWS SQS 3.2.1, Logstash-logback 8.0, Micrometer Prometheus, **Spring Boot AOP** (for @Timed), **Spring Boot Security** (permissive filter chain — pending ADR-005), **Spring Boot DevTools** (optional, runtime), Testcontainers 1.19.7, ArchUnit 1.3.0, H2 (test), **Spring Security Test**, **REST Assured** (test), **Awaitility** (test), JaCoCo, Spotless, SpotBugs, PMD 7.8.0, License plugin.

## What Does NOT Exist Yet
- No domain entities beyond TestEntity (waiting for spec)
- No real REST endpoints beyond TestEntityController
- No database schema beyond test + audit + outbox tables
- Spring Security on classpath with permissive filter chain (WebSecurityConfig) — no real auth yet
- No OAuth2/JWT implementation (placeholder security scheme in OpenAPI)
- No S3 adapter (mock only)
- No Rekognition adapter (mock only)
- No DHA/CIF real adapters (mocks only)
- No SNS/SQS real adapters (outbox poller marks published but doesn't send yet)

## Known Issues
- Multiple @RequestMapping warning on TestEntityController (ApiVersion + @RequestMapping stacking)
- Spotless google-java-format disabled (Java 21 incompatibility)
- JaCoCo threshold at 50% (stepping stone to 80% target)
- DocumentReference name collision: domain/model/DocumentReference (value object) vs infrastructure/validation/DocumentReference (Bean Validation annotation) — consider renaming annotation to @ValidDocumentRef
- Result<T> is speculative — depends on ADR-002 (Error Handling: exceptions vs Result<T>). Remove if team picks exceptions.
- OutboxPoller @Transactional removed — per-event transaction boundaries deferred until real persistence adapter is wired
- PiiField + PiiClassification removed (dead code — no fields annotated, PiiMaskingConverter handles masking via regex)
- RequestLoggingFilter removed (was duplicate of RequestResponseLoggingFilter)

## What To Build Next (PRE-REQ items from checklist)
1. SqsMessageConsumer (polls SQS, deserializes, routes to EventHandlerRegistry) — deferred until message format known
2. S3 DocumentStorage adapter scaffolding (behind interface, LocalStack for dev) — deferred until real adapter needed
3. ~~Spring Security filter chain with JWT placeholder~~ — DONE (WebSecurityConfig, permissive, pending ADR-005)
4. AbstractIntegrationTest base class (Testcontainers PostgreSQL scaffolding)
5. MDC propagation for virtual threads (TaskDecorator)

## What NOT To Build (Strategic Guidance)
- No more port interfaces — 10+2 is enough
- No more mock adapters — 8 is enough
- No more domain exceptions — 7 covers all cases (added DatabaseException + DuplicateEntityException)
- No more config classes — 16 is enough (added WebSecurityConfig)
- No Terraform/IaC until real AWS deployment is needed (zero-cost stance)
- No REST controllers/DTOs until Day 1 spec (POST-REQ)
- No domain entities until bounded contexts identified (POST-REQ)

## API Layer
| Class | Type | Purpose |
|-------|------|---------|
| ApiVersion | Annotation + Handler | URL-based API versioning (/api/v{n}/) |
| ApiResponse<T> | Record | Standard response envelope (success, error, metadata, correlationId) |
| PagedResponse<T> | Record | Generic pagination wrapper. from(Page<T>) + of(content,page,size,total) + empty(size). Content immutable via List.copyOf(). |

## Design Patterns in Use (13)
Hexagonal Architecture, Strategy (FileValidator), Chain of Responsibility (FileValidationChain),
Observer (DomainEvent/AggregateRoot), Registry (EventHandlerRegistry), Template Method (BaseEntity),
Factory Method (ApiResponse, Notification, Result), Repository (outbound ports), Adapter (mock + AWS adapters),
Value Object (DocumentMetadata, DocumentReference, Notification, AuthenticationContext),
Aggregate Root (AggregateRoot), Transactional Outbox (OutboxEvent/Poller), Composite (FileValidationChain).

## Zero-Cost Guarantee
- All AWS client configs use `@ConditionalOnProperty(name = "aws.region")` — NOT set in any application profile
- `aws.region` only set in docker-compose.yml for LocalStack (local mock AWS)
- Mock adapters (`@Profile("dev")`) handle all external service calls locally
- No Terraform, no real AWS deployment, no cost-incurring operations
- LocalStack provides S3, SQS, SNS, SecretsManager locally at zero cost

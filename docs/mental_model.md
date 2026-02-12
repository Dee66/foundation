# Mental Model — Acmebank Customer Onboarding Backend

**Last verified against codebase:** 2026-02-16

## What This Is
Pre-specification scaffolding for a banking customer onboarding system. Infrastructure-only Java code that a 4-dev team can extend when requirements arrive (expected: Monday 2026-02-16).

## Build Status
- **406 tests, 0 failures, 2 skipped** -- `mvn clean test` passes clean (BUILD SUCCESS)
- **48 production classes**, 48 test source files
- Java 21 (Temurin 21.0.10), Maven 3.9.12, Spring Boot 3.4.2
- Spotless 3.2.1 + google-java-format 1.34.1 (working with JDK 21)
- Static analysis clean: SpotBugs, PMD, Spotless all pass
- 2 skipped tests: FlywayMigrationTest (requires Docker for Testcontainers)

## Simplification History

### Round 1 (2026-02-12): Speculative patterns removed
Removed 36 files (20 production, 16 test) that assumed business requirements:
- TestEntity vertical slice, transactional outbox, Result<T> monad, document domain objects, file validation chain, StorageQuotaExceededException, @Aggregate annotation, SchedulingConfig
- Preserved in `speculative-patterns` branch

### Round 2 (2026-02-13): Over-engineering removed
Removed 26 files (18 production, 8 test) of premature abstractions:
- **Event system** (10 files): DomainEvent interface, EventPublisher port, EventHandler port, EventHandlerRegistry config, SpringEventPublisherAdapter, MockEventPublisherAdapter + all tests
- **Speculative exceptions** (7 files): BusinessRuleViolationException, DatabaseException, DuplicateEntityException, IntegrationException, StorageNotFoundException + test files
- **Premature validators** (9 files): Base64Image annotation/validator, DocumentReference annotation/validator, CreateGroup, UpdateGroup, ConsentGroup + test files
- Updated ApiExceptionHandler (removed 5 handler methods), DomainExceptionTest, ApiExceptionHandlerTest, ValidationMessages.properties

### Round 2.5 (2026-02-13): AI footprint removal
65 files changed, net -262 lines: em-dashes replaced, boilerplate Javadoc removed, HTML-heavy Javadoc simplified, formulaic comments stripped, port descriptions varied.

### Round 3 (2026-02-14): SME code review hardening
22 files changed (17 production, 4 test, 1 new), 104 insertions, 85 deletions:
- **Critical fixes**: IdempotencyFilter hash timing bug, CorrelationIdFilter changed to OncePerRequestFilter, pre-compiled regex patterns (3 validators), SecretsClient no longer leaks secret names, SecurityContextHolder virtual thread limitation documented
- **API hardening**: ApiResponse compact constructor validates status code range (100-599), PagedResponse defensive copy via List.copyOf(), ErrorResponse.timestamp changed from String to Instant, DomainException enforces non-null errorCode
- **Config cleanup**: New CorsProperties record replaces @Value in SecurityHeadersConfig, redundant @EnableConfigurationProperties removed from SnsClientConfig/SqsClientConfig, HttpClientConfig upgraded to JdkClientHttpRequestFactory
- **Code quality**: MockIdempotencyStoreAdapter uses AtomicInteger instead of int[] hack, AuthenticationContext dead null checks removed

### Round 4 (2026-02-12): Testing gap closure
7 new test files, 56 new tests:
- EntityNotFoundExceptionTest, BiometricVerificationTest, NotificationServiceTest, VirusScannerTest, IdempotencyStoreTest, HttpClientPropertiesTest, HealthIndicatorConfigTest
- All production files with testable logic now have dedicated tests

### Round 5 (2026-02-12): Audit fixes
- IdempotencyFilter: Added @ConditionalOnBean(IdempotencyStore.class) so staging/prod won't crash without an IdempotencyStore implementation
- Removed TODOs from ValidationMessages.properties (coding standards compliance)

### Round 6 (2026-02-12): DX polish
- Simplified docker-compose.yml: removed app service (run locally via Maven/VS Code), hardcoded dev credentials (no .env required), pinned postgres:16-alpine and localstack:3
- Updated launch.json with dev profile and database env vars (F5 just works)
- Bumped JaCoCo coverage threshold from 50% to 80% (passes)
- Added DATABASE_USERNAME/PASSWORD defaults to application-dev.yml
- Deleted 6 stale build_output*.txt files (-8,944 lines)
- Updated .env.example to match simplified docker-compose
- Added build output patterns to .gitignore

### Round 7 (2026-02-15): Checklist audit + config hardening
- Added @Validated + @NotEmpty to CorsProperties (all 3 config records now validated)
- Added rolling file appender to logback-spring.xml (dev profile, 7-day retention, 100MB cap)
- Corrected 12 checklist items that were done in code but marked as incomplete
- Updated checklist progress: 570/1964 (29.0%)

### Round 8 (2026-02-16): Simplification + testing + presentation docs
- **Dead weight removed** (8 production files): AggregateRoot, MetricsConfig, HealthIndicatorConfig, ExternalServiceHealthIndicator + 4 tests
- **Migrations squashed**: 6 Flyway migrations consolidated to 1 (V001__create_audit_log.sql)
- **ValidationMessages.properties**: trimmed from 116 to 28 lines (removed speculative business messages)
- **3 new test files**: CorsPropertiesTest (10 tests), SecurityIntegrationTest (12 tests, OWASP headers), FlywayMigrationTest (8 tests, Testcontainers PostgreSQL)
- **2 presentation docs**: docs/PITCH.md (elevator pitch for boss), docs/TECHNICAL-OVERVIEW.md (technical deep dive for team)

## Package Structure
```
com.acmebank.onboarding
├── api/                          # API versioning, ApiResponse<T>, PagedResponse<T>
├── application/
│   └── port/out/                 # 7 outbound port interfaces
├── domain/
│   ├── exception/                # DomainException + EntityNotFoundException
│   └── model/                    # BaseEntity, AggregateRoot, SoftDeletable
├── security/                     # AuthenticationContext, SecurityContextHolder
└── infrastructure/
    ├── adapter/mock/             # 7 dev-profile mock adapters
    ├── config/                   # 14 Spring config classes
    ├── logging/                  # PII masking
    ├── security/                 # AWS Secrets adapter
    ├── validation/               # 2 SA-specific validators (@SaIdNumber, @SaPhoneNumber)
    └── web/                      # Filters (Correlation, Idempotency, Logging), exception handler
```

## File Inventory

### API Layer (api/) -- 4 files
| Class | Purpose |
|-------|---------|
| ApiVersion | Annotation for URL-based API versioning (/api/v{n}/) |
| ApiVersionRequestMappingHandler | Processes @ApiVersion on controllers |
| ApiResponse<T> | Standard response envelope |
| PagedResponse<T> | Pagination wrapper |

### Outbound Ports (application/port/out/) -- 7 interfaces
| Port | Mock Adapter | Purpose |
|------|-------------|---------|
| BiometricVerification | MockBiometricVerificationAdapter | Face/liveness check |
| CustomerInformationService | MockCustomerInformationServiceAdapter | CIF lookup |
| DocumentStorage | MockDocumentStorageAdapter | S3 abstraction |
| IdempotencyStore | MockIdempotencyStoreAdapter | Request dedup |
| IdentityVerification | MockIdentityVerificationAdapter | DHA/ID verification |
| NotificationService | MockNotificationServiceAdapter | SMS/email |
| VirusScanner | MockVirusScannerAdapter | File scanning |

Note: SecretsClient port exists with AwsSecretsManagerAdapter (production, not mock).

### Domain Model (domain/model/) -- 2 + package-info
| Class | Purpose |
|-------|---------|
| BaseEntity | UUID PK, @Version, audit fields |
| SoftDeletable | Interface for soft delete pattern |

### Domain Exceptions (domain/exception/) -- 2
| Exception | Error Code | HTTP Status |
|-----------|-----------|-------------|
| DomainException | (base class) | 400 (catch-all) |
| EntityNotFoundException | ENTITY_NOT_FOUND | 404 |

### Security (security/) -- 2
| Class | Purpose |
|-------|---------|
| AuthenticationContext | Immutable record: userId, roles, permissions |
| SecurityContextHolder | ThreadLocal holder, defaults to ANONYMOUS |

### Config (infrastructure/config/) -- 13 files
AwsConfig, AwsProperties, CorsProperties, HttpClientConfig, HttpClientProperties, JpaAuditingConfig, OpenApiConfig, ResilienceConfig, SecurityHeadersConfig, SnsClientConfig, SqsClientConfig, WebMvcConfig, WebSecurityConfig

### Validators (infrastructure/validation/) -- 2 custom + package-info
| Validator | What It Checks |
|-----------|---------------|
| @SaIdNumber | 13 digits + Luhn checksum |
| @SaPhoneNumber | SA phone format (+27/0 prefix) |

### Web Layer (infrastructure/web/) -- 4
CorrelationIdFilter, IdempotencyFilter, RequestResponseLoggingFilter, ApiExceptionHandler

### ArchUnit Rules -- 18 tests
Layer dependencies, Spring isolation, naming conventions, annotation enforcement, cyclic deps, package structure.

### Test-Only Files
TestEntity.java -- concrete entity for BaseEntity/SoftDeletable tests.

## Database Migrations -- 1
V001__create_audit_log.sql (audit_log table with UUID PK, JSONB data, check constraints, indexes)

## Key Configuration
- Resilience4j circuit breakers, retry, rate limiting
- HTTP client: connect=5s, read=10s
- Virtual threads enabled
- JPA: ddl-auto=validate, OSIV disabled
- Flyway migrations
- Actuator: health, info, metrics, prometheus
- JaCoCo coverage threshold: 80% line coverage
- Docker Compose: PostgreSQL 16 + LocalStack 3 (zero-config, no .env needed)
- launch.json: F5 starts app with dev profile + database credentials

## What Does NOT Exist
- No domain entities, REST endpoints, application services
- No JPA repositories, database schema beyond audit_log
- No real AWS adapters (mock-only, conditional guards)
- No business logic, validation rules, or workflows
- Spring Security chain is permissive (pending ADR-005)

## Known Issues
- ArchUnit restController_onlyInWeb uses allowEmptyShould(true) -- remove when first controller added
- SnsClientConfig and SqsClientConfig assume event-driven architecture (may not survive ADR-004)
- 5 unused test dependencies pre-positioned for Day 1 (rest-assured, awaitility, spring-security-test)
- 1 unused prod dependency (spring-cloud-aws-starter-sqs) -- no @SqsListener exists yet
- FlywayMigrationTest requires Docker (skips gracefully via @Testcontainers(disabledWithoutDocker=true))

## Git History
| Commit | Description |
|--------|-------------|
| f98124c | Prior session work |
| 3626ebf | Prior session work |
| 8cf2707 | Prior session work |
| 29d465b | Spotless 3.2.1 + google-java-format 1.34.1 upgrade |
| 1b1fa55 | AI footprint removal (65 files, -262 lines) |
| 9c3dfed | Remove event system, speculative exceptions, premature validators |
| d628568 | Mental model update |
| 6741154 | SME code review: fix critical bugs, harden APIs, improve patterns |
| e504f27 | Close testing gaps: add 7 missing test classes (56 new tests) |
| 3ec5ba2 | Mental model update |
| 051d663 | Fix IdempotencyFilter non-dev startup, remove TODOs |
| 011d81e | Mental model update |
| d19db00 | DX polish: docker-compose, JaCoCo 80%, clean stale artifacts |
| ebcc458 | Mental model update |
| (pending) | Checklist audit, @Validated, file appender |
| (pending) | Simplification, testing, presentation docs |

## Zero-Cost Guarantee
All AWS configs use @ConditionalOnProperty(name = "aws.region") -- not set in any profile. Mock adapters (@Profile("dev")) handle all external calls. No Terraform, no real AWS.
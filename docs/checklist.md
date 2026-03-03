# Scaffolding Checklist -- AcmeBank Customer Onboarding

**Purpose**: Track what's built, what's safe to do now, and what must wait for requirements.
**Last updated**: 2026-02-13 (Round 19)

---

## Build Status

| Metric | Value |
| -------- | ------- |
| Tests | 493 passing, 0 failures, 1 skipped |
| Production files | 62 (50 Java + 12 package-info) |
| Test files | 53 |
| Coverage threshold | 90% line (JaCoCo enforced) |
| Static analysis | Spotless + SpotBugs + PMD -- all clean |

---

## 1. Architecture & Structure

- [x] Hexagonal architecture (domain / application / infrastructure)
- [x] ArchUnit enforcement (18 rules, layer boundaries, naming, annotations)
- [x] Package-info.java on all leaf packages (13 files)
- [x] DDD-aligned package layout (ports, adapters, domain model)
- [x] Inbound port package ready (`application/port/in/`)
- [ ] Module structure decision (ADR-001 -- monolith vs multi-module)
- [ ] Domain model approach decision (ADR-003 -- anemic vs rich DDD)

## 2. Domain Layer

- [x] `BaseEntity` -- UUID PK, `@Version` optimistic locking, audit fields
- [x] `SoftDeletable` interface
- [x] `DomainException` -- sealed, permits `EntityNotFoundException`
- [x] `EntityNotFoundException` -- final, null-guarded constructor
- [ ] Domain entities (awaiting requirements)
- [ ] Value objects (awaiting requirements)
- [ ] Aggregates and business rules (awaiting requirements)

## 3. Outbound Ports (8 interfaces)

| Port | Interface | Mock Adapter | Tests |
| ------ | ----------- | ------------- | ------- |
| Biometrics | `BiometricVerification` | `MockBiometricVerificationAdapter` | Yes |
| CIF | `CustomerInformationService` | `MockCustomerInformationServiceAdapter` | Yes |
| Documents | `DocumentStorage` | `MockDocumentStorageAdapter` | Yes |
| Idempotency | `IdempotencyStore` | `MockIdempotencyStoreAdapter` | Yes |
| Identity | `IdentityVerification` | `MockIdentityVerificationAdapter` | Yes |
| Notifications | `NotificationService` | `MockNotificationServiceAdapter` | Yes |
| Virus scan | `VirusScanner` | `MockVirusScannerAdapter` | Yes |
| Secrets | `SecretsClient` | `MockSecretsClientAdapter` | Yes |

- [x] All 8 ports have mock adapters (`@Profile("dev")`)
- [x] All 8 ports + mocks have dedicated test files
- [x] `BiometricVerification` records validate confidence bounds [0.0, 1.0]
- [x] `MockDocumentStorageAdapter.download()` throws `EntityNotFoundException` on miss
- [x] `MockIdentityVerificationAdapter` masks ID numbers in reference strings
- [x] `AwsSecretsManagerAdapter` -- real AWS client, `@ConditionalOnProperty(aws.region)`
- [x] `AwsSecretsManagerAdapter` -- `Clock` injection for testable TTL logic

## 4. API Layer

- [x] `ApiResponse<T>` envelope with validated status code range
- [x] `PagedResponse<T>` with `List.copyOf()` defensive copy
- [x] `ErrorResponse` -- standalone record, timestamp as Instant, correlationId
- [x] `ApiVersion` annotation + `ApiVersionRequestMappingHandler`
- [x] `ApiExceptionHandler` -- 11 exception types mapped to HTTP status codes
- [x] OpenAPI 3.0 config (SpringDoc 2.6.0), relative server URL
- [ ] REST controllers (awaiting requirements)
- [ ] API contracts / request-response DTOs (awaiting requirements)

## 5. Security

- [x] `AuthenticationContext` -- immutable record, `Set.copyOf()` for roles/permissions
- [x] `SecurityContextHolder` -- ThreadLocal, ANONYMOUS default
- [x] CORS deny-by-default (empty allowed-origins in base config)
- [x] Profile-specific CORS (dev: localhost, staging/prod: acmebankbank.co.za)
- [x] Security headers via Spring Security DSL (X-Content-Type-Options, X-Frame-Options, HSTS, CSP, Permissions-Policy, Referrer-Policy, Cache-Control)
- [x] PII masking in logs (`PiiMaskingConverter` -- ID numbers, phone numbers, emails)
- [x] Correlation ID on every request (`CorrelationIdFilter` -> MDC -> response header)
- [x] Request body limits (Tomcat 2MB form, multipart 10MB file / 25MB request)
- [x] OWASP dependency-check plugin (`mvn verify -Psecurity-check`)
- [ ] Authentication strategy (ADR-005 -- JWT vs IDP vs hybrid)
- [ ] Spring Security filter chain hardening (currently permissive)
- [ ] POPIA/FICA compliance implementation (awaiting requirements)

## 6. Web Filters

- [x] `CorrelationIdFilter` -- `OncePerRequestFilter`, UUID generation, MDC propagation
- [x] `IdempotencyFilter` -- SHA-256 hashing, `@ConditionalOnBean`, safe method bypass
- [x] `RequestResponseLoggingFilter` -- DEBUG-level request/response logging
- [x] `RequestMetricsFilter` -- Micrometer timer, URI normalization (UUID/numeric)
- [x] Filter chain end-to-end tests (POST plumbing, CORS, headers, correlation ID)

## 7. Config

- [x] `@ConfigurationProperties` records with `@Validated` (CorsProperties, HttpClientProperties, AwsProperties)
- [x] Profile-specific YAML (base, dev, staging, prod, test)
- [x] Virtual threads enabled
- [x] OSIV disabled
- [x] HTTP response compression (JSON/XML, min 1KB)
- [ ] Resilience library (circuit breaker + retry); add when outbound adapters have real implementations
- [x] HTTP client config (JdkClientHttpRequestFactory, connect=5s, read=10s)
- [x] Actuator: health, info, metrics, prometheus (port 9090 in staging/prod)
- [x] `ProfileConfigurationTest` validates all 5 YAML configs

## 8. Database

- [x] PostgreSQL 16 (Testcontainers for integration tests, H2 for unit tests)
- [x] HikariCP (max 100 prod, 50 staging, 10 dev, 5s connect timeout, 60s leak detection)
- [x] Flyway migration V001 (audit_log table, UUID PK, JSONB, indexes)
- [x] `FlywayMigrationTest` -- Testcontainers, skips gracefully without Docker
- [ ] Domain entity tables (awaiting requirements)
- [ ] JPA repositories (awaiting requirements)

## 9. Logging & Audit

- [x] Structured JSON logging (logstash-logback-encoder)
- [x] `AuditLogger` + `AuditEvent` -- structured audit trail (success/failure/denied)
- [x] PII masking via `PiiMaskingConverter`
- [x] Rolling file appender in dev (7-day retention, 100MB cap)
- [x] Correlation ID in all log lines (via MDC)
- [x] Test logging level configured (AUDIT logger = DEBUG in test)

## 10. Docker & Deployment

- [x] 3-stage Dockerfile (build -> jlink JRE -> Alpine 3.21 runtime)
- [x] Non-root user, ZGC, `MaxRAMPercentage=75%`
- [x] docker-compose: PostgreSQL 16 + LocalStack 3 (zero-config)
- [x] CI quality-gates.yml: Build, Test, Quality, Security, Container (5 gates)
- [x] Container gate: Trivy scan + PostgreSQL smoke test
- [x] `launch.json` -- F5 starts app with dev profile
- [x] Makefile with DX shortcuts (build, test, format, run, up, down)

## 11. Testing

- [x] JUnit 5 + AssertJ (no assertEquals)
- [x] `@Nested` + `@DisplayName` grouping throughout
- [x] ArchUnit (18 rules enforcing hexagonal boundaries)
- [x] Integration tests (`@SpringBootTest` + Testcontainers)
- [x] Security integration tests (OWASP headers, CORS enforcement)
- [x] Profile configuration tests (all 5 profiles validated)
- [x] Filter chain end-to-end tests
- [x] No `@Disabled` tests, no `Thread.sleep` in tests
- [x] Clock injection for time-dependent tests (AwsSecretsManagerAdapter)

## 12. Validation

- [x] `@SaIdNumber` -- 13 digits, date of birth (month 01-12, valid day for month), citizenship digit (0 or 1), Luhn mod-10 checksum
- [x] `@SaPhoneNumber` -- SA format, exactly 9 digits after prefix
- [ ] Business validation rules (awaiting requirements)

## 13. Documentation

- [x] `docs/mental_model.md` -- single source of truth, updated each round
- [x] `docs/ARCHITECTURE.md` -- architecture overview
- [x] `docs/DEVELOPER_GUIDE.md` -- setup and contribution guide
- [x] `docs/TECHNICAL_OVERVIEW.md` -- technical deep dive
- [x] `docs/RESEARCH_FACIAL_RECOGNITION_EKYC.md` -- eKYC research (1021 lines)
- [x] `docs/adr/` -- 5 ADRs + template
- [x] `.github/copilot-instructions.md` -- AI agent instructions
- [x] `AGENTS.md` -- AI agent guidelines
- [x] `CONTRIBUTING.md` -- contribution guidelines

---

## Day 1 Readiness -- What the Spec Will Trigger

When requirements arrive, these areas will need implementation:

### Immediate (first sprint)

1. **Domain entities** -- define aggregates, value objects, relationships
2. **Database schema** -- Flyway migrations for business tables
3. **REST controllers** -- endpoints under `infrastructure/web/`
4. **Inbound ports** -- use case interfaces in `application/port/in/`
5. **Application services** -- orchestrate ports, enforce business rules

### Second sprint

1. **Real adapters** -- replace mocks with AWS/external service integrations
2. **Authentication** -- decide ADR-005, implement token validation
3. **Business validation** -- domain-specific rules beyond format checks
4. **State machine** -- onboarding workflow steps and transitions

### Infrastructure already in place

- Error handling (sealed exceptions, global handler, correlation IDs)
- Logging (structured JSON, PII masking, audit trail)
- Security headers (OWASP, CORS, CSP, HSTS)
- Docker (3-stage build, compose, CI gates including container scan)
- Testing infrastructure (JUnit 5, Testcontainers, ArchUnit, JaCoCo 90%)
- Request pipeline (filters: correlation, idempotency, metrics, logging)
- API versioning and response envelopes
- Database foundation (Flyway, HikariCP, BaseEntity, SoftDeletable)

---

## Pending Decisions (Require Requirements or Team Input)

| Decision | ADR | Status |
| ---------- | ----- | -------- |
| Monolith vs multi-module | ADR-001 | Proposed |
| Domain model approach | ADR-003 | Proposed |
| Sync vs async scope | ADR-004 | Proposed (SNS/SQS removed, re-add if needed) |
| Authentication strategy | ADR-005 | Proposed |
| Biometric data residency | -- | Research done, needs ADR |
| Frontend technology | -- | Research suggests React, not decided |

## Known Issues

| Issue | Impact | Action |
| ------- | -------- | -------- |
| `SecurityContextHolder` uses `ThreadLocal` not `ScopedValue` | Virtual thread safe but not optimal | Migrate when `ScopedValue` is stable (Java 25+) |
| SpringDoc pinned at 2.6.0 | 2.8.x pulls Spring 6.3.x, breaks enforcer | Wait for Boot 3.5+ |
| Spring Security chain permissive | All endpoints open | Harden once ADR-005 decided |
| `permissionsPolicy()` deprecated | Spring Security 6.4 deprecation warning | Cosmetic, no functional impact |
| 3 ArchUnit rules use `allowEmptyShould(true)` | No controllers/repos/services yet | Remove when first @RestController/@Repository/@Service added |
| `FlywayMigrationTest` requires Docker | 2 skipped tests without Docker | Expected behaviour |
| `mvn spotless:apply` can corrupt imports | Duplicates import blocks in edited files | Use with caution, verify imports after |

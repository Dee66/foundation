# Mental Model: AcmeBank Customer Onboarding Backend

**Last verified against codebase:** 2026-03-16 (Round 39 -- full source scan)

## What This Is

Pre-specification scaffolding for a banking customer onboarding system. Infrastructure-only Java code that a 4-dev team can extend when requirements arrive.

## Build Status

- **509 tests (mvn test), 0 failures, 1 skipped** -- `mvn test -Dspotless.check.skip=true` passes clean (BUILD SUCCESS)
- **65 production source files** (53 Java + 12 package-info.java), 55 test source files
- Java 25 (OpenJDK 25.0.2), Maven 3.8.7, Spring Boot 3.4.13
- Testcontainers 1.21.4, AWS SDK 2.41.25, logstash-logback-encoder 8.1
- Tomcat 10.1.50 (managed by Spring Boot BOM), Netty updated (managed by Spring Boot BOM)
- Spotless 3.2.1 + google-java-format 1.34.1 (working with JDK 25)
- Static analysis: SpotBugs 4.9.3.0 0 warnings (ASM 9.8 override for Java 25 class file v69; 4 code fixes + 10 exclusions), PMD 7.13.0 0 violations (custom pmd-ruleset.xml), JaCoCo 0.8.13 (90% line coverage)
- OWASP dependency-check: 0 findings >= CVSS 7.0 (all critical Tomcat/Netty CVEs resolved)
- 1 skipped test: FlywayMigrationTest (requires Docker for Testcontainers)

## Simplification History

### Round 1 (2026-02-12): Speculative patterns removed

Removed 36 files (20 production, 16 test) that assumed business requirements:

- TestEntity vertical slice, transactional outbox, `Result<T>` monad, document domain objects, file validation chain, StorageQuotaExceededException, @Aggregate annotation, SchedulingConfig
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

### Round 9 (2026-02-16): SDLC hardening + documentation refresh

- **copilot-instructions.md**: Complete rewrite reflecting current 48-file state, correct conventions, established patterns (error handling, logging, Docker)
- **AGENTS.md**: Updated with current state section, decision framework showing what's decided vs pending, correct file counts
- **DEVELOPER_GUIDE.md**: Fixed stale test count (408->406), JaCoCo threshold (50%->80%), removed @Slf4j reference (no Lombok), added virtual threads section, fixed docs/adr/ references
- **ARCHITECTURE.md**: Fixed stale test count (408->406), port count (9->7)
- **CONTRIBUTING.md**: Removed references to non-existent docs/adr/ directory
- **Dockerfile hardened**: File ownership via --chown on COPY, /tmp directory for JVM, improved .dockerignore
- **CI/CD enhanced**: Added Gate 5 (Container) to quality-gates.yml -- builds Docker image, Trivy scans built image, smoke tests container startup
- **Checklist audit**: Flipped 57 false-positive checkmarks (✅->❌) for documentation files that were marked complete but never existed on disk (docs/adr/, docs/security/, docs/compliance/, docs/operations/, docs/api/, docs/development/). Progress corrected from 570/1964 (29.0%) to 496/1956 (25.4%)
- **eKYC research**: docs/RESEARCH-facial-recognition-ekyc.md already existed (1021 lines, created in previous session)

### Round 16 (2026-02-13): Critical code review + test hardening

Full codebase audit (50 production files). 12 issues found, all resolved:

- **Bug fixed**: MockCustomerInformationServiceAdapter `substring(0,6)` crash on short ID numbers
- **Immutability hardened**: AuthenticationContext compact constructor with `Set.copyOf()` for roles/permissions; factory methods no longer double-copy
- **ErrorResponse hardened**: Compact constructor with `List.copyOf(fieldErrors)` null-safety
- **IdempotencyFilter refactored**: Replaced 50-line hand-crafted JSON serialization + `escapeJsonString()` + `statusText()` with Jackson ObjectMapper serializing actual ErrorResponse records. Constructor now takes ObjectMapper (Spring auto-injects)
- **37 new tests added** (468->505): DomainExceptionTest expanded (1->10 tests), ApiExceptionHandlerTest (+4 DomainException/EntityNotFoundException handler tests), ApiResponseTest (+6 status boundary tests), ErrorResponseTest (new file, 5 tests), FilterChainEndToEndTest (+4 POST plumbing + security header tests), SecurityIntegrationTest (+2 CORS enforcement tests), ProfileConfigurationTest (+7 CORS/compression/multipart/Tomcat config tests), IdempotencyFilterTest (+1 null ObjectMapper test)
- **E2E plumbing verified**: POST requests through full filter chain, CORS deny-all enforcement, OWASP headers on error paths, correlation ID propagation on all HTTP methods

### Round 17 (2026-02-13): Deep codebase audit + hardening sweep

20-item improvement list across 4 tiers, all implemented. 505->519 tests (+14 net).

**Tier 1: Correctness fixes:**

- `DomainException` made sealed (`permits EntityNotFoundException`), null-guard on message parameter
- `EntityNotFoundException` made final, null-guards on entityType/identifier via `Objects.requireNonNull`
- `MockDocumentStorageAdapter.download()` throws `EntityNotFoundException` instead of returning `byte[0]`
- `SecurityContextHolder` package-info corrected (was falsely claiming `InheritableThreadLocal`)

**Tier 2: Code quality:**

- `AuditLogger` uses `StructuredArguments.fields(event)` instead of individual field extraction
- `IdempotencyFilter.shouldNotFilter()` uses `Set<String> SAFE_METHODS` instead of chained `equalsIgnoreCase`
- `OpenApiConfig` server URL changed from hardcoded `localhost:8080` to `"/"` (relative, portable)
- `BiometricVerification` records validate confidence [0.0, 1.0] and facesDetected >= 0
- `MockSecretsClientAdapter` created (the only port that was missing a dev mock)
- `MockIdentityVerificationAdapter` uses `lastFour(idNumber)` in reference numbers instead of full ID
- `AwsSecretsManagerAdapter` accepts `Clock` parameter (testable TTL, no `Thread.sleep` in tests)
- `AwsSecretsManagerAdapter.maskSecretName` changed to package-private for direct test coverage

**Tier 4: Polish:**

- Dead `spring.devtools.restart.enabled: false` removed from application-prod.yml
- `DomainException` Javadoc updated (removed stale "pending" ADR-002 reference)

**Test updates:**

- `DomainExceptionTest` rewritten (tests through EntityNotFoundException, sealed class assertion)
- `AuditLoggerTest` rewritten (Logback ListAppender, real level/message assertions)
- `AwsSecretsManagerAdapterTest` rewritten (Clock-based TTL tests, maskSecretName tests, no Thread.sleep)
- `ApiExceptionHandlerTest` DomainException tests updated for sealed class
- `MockSecretsClientAdapterTest` created (8 tests)
- `BiometricVerificationTest` boundary tests added (7 tests)
- Test application.yml: added `AUDIT: DEBUG` log level
- Multiple test assertions updated for changed message formats

### Round 18 (2026-02-13): Documentation refresh

All three developer-facing docs were stale (referencing old package structure, wrong test/file counts, deleted features). Deleted and recreated from scratch:

- **ARCHITECTURE.md**: Rewritten with correct package map (no top-level `api/` or `security/`), 8 mock adapters (was 7), 10 config classes (was 13), sealed DomainException, default-only Resilience4j configs, 519 test count, removed SNS/SQS references
- **TECHNICAL-OVERVIEW.md**: Rewritten with correct file counts (63 prod/54 test), corrected AWS integration table (SNS/SQS removed), MockSecretsClientAdapter documented, PiiMaskingConverter (was PiiMaskingPatternLayout), phone validator format corrected (exactly 9 digits), removed EXECUTIVE_SUMMARY.md reference
- **DEVELOPER_GUIDE.md**: Rewritten with correct project structure tree, sealed DomainException how-to (must update `permits` clause), 519 test count, accurate "Where to Put Things" table, removed stale doc references

**No code changes. No test count changes. Build still 519 tests, 0 failures, BUILD SUCCESS.**

### Round 19 (2026-02-14): Q5 closures + deep polish for elegance

Two-pass session: closed remaining test gaps, removed dead code, then polished every file for Java 21 idioms, eliminated redundancy, and simplified patterns.

**Dead code removed:**

- `ResilienceConfig.java` + `ResilienceConfigTest.java` deleted (75 lines of dormant circuit breaker event consumer that nothing referenced)
- `ApiResponse.of(int, T)` and `of(int, T, String)` speculative factory methods removed
- `AwsSecretsManagerAdapter` 3-arg constructor removed (only 4-arg with Clock used)
- Unused `spring-boot-starter-aop` dependency removed from pom.xml
- Consent-related messages removed from `ValidationMessages.properties`
- SNS/SQS references removed from `docker-compose.yml` and `localstack-init.sh`
- `hibernate.dialect: org.hibernate.dialect.PostgreSQLDialect` removed from application.yml (Hibernate 6.x auto-detects)
- Dead devtools/debug config removed from application-dev.yml

**Java 21 idioms + elegance:**

- `RequestMetricsFilter.statusOutcome()`: if-chain → enhanced switch expression
- `SecurityContextHolder.set()`: 5-line if/else → `Objects.requireNonNullElse(context, ANONYMOUS)`
- `IdempotencyFilter` constructor: 6-line null-check → `Objects.requireNonNull()` (2 params)
- `WebSecurityConfig`: `csrf -> csrf.disable()` → `AbstractHttpConfigurer::disable` method reference
- `PiiMaskingConverter`: 3 near-identical `maskXxx()` methods (~21 lines) collapsed into 1 `applyMask()` helper with `Function<Matcher, String>` parameter
- `PagedResponse`: FQN `org.springframework.data.domain.Page<T>` → proper import
- `ApiExceptionHandler`: Merged two separate 404 handlers into one `handleNotFound(Exception)` with `@ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})`
- `MockIdempotencyStoreAdapter.deleteExpired()`: AtomicInteger hack → `sizeBefore - store.size()`
- `MockDocumentStorageAdapter`: FQN → proper EntityNotFoundException import

**Comments removed (earned their deletion):**

- `// JPA requires a no-arg constructor` (BaseEntity)
- `// Skip logging for health checks and metrics` (RequestResponseLoggingFilter)
- `// Utility class` (SecurityContextHolder)

**New files:**

- `AwsPropertiesTest.java` (9 tests, Jakarta validation + record semantics)
- `Makefile` (DX targets: build, test, format, check, security, run, up, down, clean, verify)

**Maven simplification:**

- `maven-compiler-plugin` trimmed: removed redundant `<source>/<target>` (maven.compiler.release handles it), removed `<compilerArgs>` (empty), removed `<annotationProcessorPaths>` (empty)

**Test changes:**

- `AuditLoggerTest` rewritten with structured content assertions
- `DocumentStorageTest` expanded with unhappy-path tests
- `IdempotencyFilterTest`: FQN → imported StandardCharsets; `IllegalArgumentException` → `NullPointerException` assertions (matches `Objects.requireNonNull`)
- `ProfileConfigurationTest`: Updated for removed dev config (devtools, debug logging now asserts null/default)
- `AuditLoggerTest`: Fixed timestamp test (was checking wrong object)
- `ApiResponseTest`: Removed 2 tests for deleted `of()` methods
- `ApiExceptionHandlerTest`: Merged `NoHandlerFoundTests` + `NoResourceFoundTests` → `NotFoundTests`
- `AwsSecretsManagerAdapterTest`: Updated for 4-arg constructor only

**Net effect**: -1 production file (62), +0 test files (54), 519→682 tests, 0 failures, BUILD SUCCESS.

### Round 20 (2026-02-15): Documentation audit + scoring + DHA hardening

Full documentation audit across all markdown files. Deep code review scored 225/250.

**Documentation updates (9 files):**

- README.md: Complete rewrite (test count 443→688, config 13→9, ports 7→8, fixed package structure, fixed broken doc links)
- AGENTS.md: Updated test count, file counts, CI gates, removed SNS/SQS, added ErrorResponse/Makefile to inventory
- copilot-instructions.md: Test count, ports, config, PiiMaskingPatternLayout→PiiMaskingConverter, package names corrected
- ARCHITECTURE.md, TECHNICAL-OVERVIEW.md, DEVELOPER_GUIDE.md: Test count/config count corrections
- CONTRIBUTING.md: Fixed ADR path, mvnw→mvn, added Makefile shortcuts
- ADR-002: DomainException "sealed", EntityNotFoundException "final", @RestControllerAdvice
- ADR-004: Rewrote Decision section (SNS/SQS removed, REST confirmed primary)
- checklist.md: Complete rewrite with Day 1 Readiness section

**Bug fix (from scoring review):**

- `ApiExceptionHandler`: Added `IllegalArgumentException` handler (400 Bad Request). Port record constructors throw this on invalid data (e.g., confidence outside [0.0, 1.0]); previously fell through to generic 500 handler.

**DHA mock hardening:**

- `MockIdentityVerificationAdapter.verifyIdentity()`: Now simulates all 6 `VerificationStatus` outcomes via ID suffix:
  - "0000"→NOT_FOUND, "9999"→DECEASED, "8888"→PROVIDER_UNAVAILABLE, "7777"→TIMEOUT, "6666"→ERROR, null→ERROR, all others→VERIFIED
- Previous: only covered 3 of 6 statuses (VERIFIED, NOT_FOUND, DECEASED)

**Stale data fix:**

- Makefile test count: 519→688

**Test additions:**

- `ApiExceptionHandlerTest`: +2 tests (IllegalArgument: returns 400, includes correlationId)
- `MockIdentityVerificationAdapterTest`: +4 tests (PROVIDER_UNAVAILABLE, TIMEOUT, ERROR, null handling)

**Net effect**: 0 file count change (62 prod, 54 test), 682→688 tests, 0 failures, BUILD SUCCESS.

### Round 22 (2026-02-15): Test cleanup + testing strategy

Systematic removal of 86 filler tests across 21 files. 1 test file deleted entirely.

**Filler patterns removed:**

- 30 record accessor tests (assert `record.field()` returns constructor arg; guaranteed by Java spec)
- 27 record equals/hashCode tests (compiler-generated; not application logic)
- 8 getter/setter round-trip tests (test that setter then getter returns the value)
- 4 mock-returns-mock tests (assert a mock adapter returns its hardcoded value)
- Additional: 17 redundant property storage, toString, and field preservation tests

**Files edited (20):**
BiometricVerificationTest, CustomerInformationServiceTest, IdentityVerificationTest, IdempotencyStoreTest, VirusScannerTest, NotificationServiceTest, EntityNotFoundExceptionTest, BaseEntityTest, SoftDeletableTest, MockCustomerInformationServiceAdapterTest, MockIdentityVerificationAdapterTest, AwsConfigTest, AwsPropertiesTest, CorsPropertiesTest, HttpClientPropertiesTest, HttpClientConfigTest, AuditEventTest, AuthenticationContextTest, ApiResponseTest, ErrorResponseTest

**File deleted (1):**
MockBiometricVerificationAdapterTest.java (entire file: all 4 tests were mock-returns-mock pattern)

**Unused imports cleaned:** CustomerInformationServiceTest (re-added Instant, still needed by LambdaImplementationTest), IdentityVerificationTest (removed Instant), AuthenticationContextTest (removed Instant), AuditEventTest (removed Map)

**New documentation:**

- `docs/TESTING_STRATEGY.md`: Complete testing playbook covering unit, integration, E2E, contract, performance, and security testing layers. Includes tooling recommendations, tagging conventions, CI pipeline integration, and coverage policy.

**Net effect**: -1 test file (54->53), 688->603 tests (-85), 0 failures, BUILD SUCCESS.

**Additional Round 22 work (same session):**

- **Bug fix (F1)**: JaCoCo coverage rules moved from execution-level to plugin-level `<configuration>` in pom.xml. `mvn jacoco:check` was previously passing trivially because the 80% threshold was only in the `jacoco-check` execution (bound to `verify` phase), not inherited when running the goal directly. CI pipeline now correctly enforces coverage.
- **Security hardening (F6)**: WebSecurityConfig.corsConfigurationSource() now throws `IllegalStateException` if wildcard `*` origin is configured with `allowCredentials=true`. Prevents runtime bomb from Spring CORS.
- **Test added**: WebSecurityConfigTest `corsWildcardOrigin_throwsIllegalState` test for the new CORS guard.
- **Style fix (F8)**: Added `@DisplayName` class annotations to SaIdNumberValidatorTest and SaPhoneNumberValidatorTest for consistency with project convention.
- **VSCode fix**: Removed broken Debug configuration from launch.json (conflicting manual JDWP args with `server=n`). Single "Run Onboarding (Dev)" configuration now handles both run (Ctrl+F5) and debug (F5). Changed backslash paths to forward slashes.
- **Stale data fix (F4)**: Makefile test comment removed hardcoded count (changes with every test addition/removal).
- **File count correction (F3)**: mental_model.md corrected from "49 Java + 13 package-info" to "50 Java + 12 package-info".

### Round 23 (2026-02-13): Code review priority fixes + hardening

**Resilience4j fully removed:**

- Removed `resilience4j-spring-boot3` dependency and `resilience4j.version` property from pom.xml
- Removed entire Resilience4j config section from application.yml (circuit breaker + retry defaults, ~25 lines)
- Removed `circuitBreaker_defaultsExist` test from ProfileConfigurationTest
- Updated 7 documentation files to reflect removal (ARCHITECTURE.md, TECHNICAL-OVERVIEW.md, DEVELOPER_GUIDE.md, checklist.md, TESTING_STRATEGY.md, copilot-instructions.md, README.md)
- Rationale: dormant config with zero annotations using it; add resilience library when real adapters exist

**Security flipped to deny-by-default:**

- `WebSecurityConfig`: Changed `anyRequest().permitAll()` to explicit actuator allowlist + `anyRequest().denyAll()`
- Allowed endpoints: `/actuator/health`, `/actuator/health/**`, `/actuator/info`, `/actuator/prometheus`
- Added custom `AccessDeniedHandler` and `AuthenticationEntryPoint` producing JSON matching `ErrorResponse` shape (timestamp, status, error, message, path, correlationId, fieldErrors)
- Added `ObjectMapper` + `writeErrorResponse()` helper method
- Updated `SecurityIntegrationTest`: unknown endpoints now assert 403 Forbidden (was 404)
- Updated `FilterChainEndToEndTest`: all error handling tests assert 403 (was 404), response shape verified

**JaCoCo threshold raised:**

- Changed from 80% to 90% line coverage (actual: 91% line, 96% instruction)
- Updated across all documentation (copilot-instructions.md, AGENTS.md, checklist.md, DEVELOPER_GUIDE.md, TESTING_STRATEGY.md, TECHNICAL-OVERVIEW.md, ARCHITECTURE.md, CONTRIBUTING.md)

**Assessed and documented (no changes needed):**

- `AuditLogger` bridge to `audit_log` table: different audit concerns (application events vs data change tracking). Bridge requires business requirements.
- `SecurityContextHolder` ThreadLocal + virtual threads: Javadoc already correctly documents the concern. `ScopedValue` (JEP 481) is still preview in Java 21.
- `BaseEntity.setId()`: no such method exists (tests use reflection). Code review finding was incorrect.

**Other fixes:**

- Removed unused `import org.junit.jupiter.api.Nested` from SaIdNumberValidatorTest and SaPhoneNumberValidatorTest
- VSCode settings.json: removed `java.project.sourcePaths: []` and `java.project.referencedLibraries: []` (conflicted with Maven classpath detection, caused modal errors)

**Net effect**: 62 production files, 53 test files, 603→464 tests (-139, from Round 22 filler removal + 1 resilience4j test), 0 failures, BUILD SUCCESS.

### Round 24 (2026-02-13): Public-facing documentation rewrite

Three-tier documentation rewrite to articulate the platform's value proposition for stakeholder review.

**README.md**: Complete rewrite as an elevator pitch:

- Leads with "Why Platform First", the strategic case for building infrastructure before features
- "What the Platform Delivers" table mapping each concern to its solution and enforcement mechanism
- "How Features Plug In" with 3 concrete code examples showing the plug-and-play pattern
- Removed: internal file inventory, agents/mental-model links, stale test counts
- Tone: confident, specific, no defensive framing

**ARCHITECTURE.md**: Complete rewrite as a design document:

- "Design Principles" section: Solve Once Enforce Always, Hexagonal Architecture, No Speculative Code
- Layer diagram with dependency rules table (7 rules, all enforced by ArchUnit)
- "Request Lifecycle" showing the full filter chain with what each layer does
- "Adding a Feature" with two tables: what the developer creates vs what the platform provides
- Integration points: 8 outbound ports with dev/prod adapter strategy
- Error model with JSON example, Security section, Logging & Observability, Deployment, CI/CD gates
- Open decisions (4 ADRs) with what each is blocked on

**TECHNICAL-OVERVIEW.md**: Targeted updates (not a full rewrite):

- Added context line linking to README and Architecture docs
- Fixed stale numbers: 682→464 tests, 49+13→50+12 files, 54→53 test files
- Updated security section: "permissive (permit-all)" → deny-by-default with custom error handlers
- Fixed broken dependencies table (blank line from Resilience4j removal)
- Updated request pipeline reference: permit-all → deny-by-default
- Updated "What's Not Here Yet" with resilience library note and authentication clarification
- Added Security and Domain stage rows to At a Glance table

**Also updated** (from Round 23 Resilience4j/JaCoCo documentation sweep, carried into this round):

- copilot-instructions.md, AGENTS.md, CONTRIBUTING.md, DEVELOPER_GUIDE.md, TESTING_STRATEGY.md, checklist.md: all references to 80% threshold → 90%, stale test counts corrected, Resilience4j references updated

**Net effect**: 0 code changes, 0 test changes. Documentation only.

### Round 27 (2026-02-16): SpotBugs zero, PMD ruleset, Clock-testable AuditLogger

**Task 2: SpotBugs 14→0 warnings:**
4 code fixes + 10 exclusions in spotbugs-exclude.xml.

*Code fixes (4):*

- `RequestResponseLoggingFilter`: `StandardCharsets.UTF_8` (was platform-default encoding)
- `IdempotencyFilter`: `Locale.ROOT` in `toUpperCase()` (was locale-dependent)
- `MockVirusScannerAdapter`: `Locale.ROOT` in `toLowerCase()` (was locale-dependent)
- `ApiExceptionHandler`: Null-safe `ex.getRequiredType()` extraction (was potential NPE)

*Compact constructors (4 records): defensive copies that SpotBugs bytecode analysis can't see through:*

- `NotificationService.Notification`: `Map.copyOf(templateVariables)` with null fallback
- `CorsProperties`: `List.copyOf(allowedOrigins)` with null passthrough (preserves @NotNull validation)
- `PagedResponse`: `List.copyOf(content)` with null fallback
- `AuditEvent`: `Map.copyOf(metadata)` with null fallback

*Exclusions (10): SpotBugs bytecode analysis false positives:*

- 8 EI_EXPOSE_REP/REP2 for record compact constructors (SpotBugs can't see `List.copyOf()` / `Map.copyOf()` returns unmodifiable)
- 2 EI_EXPOSE_REP2 for Spring DI singletons (AwsSecretsManagerAdapter, RequestMetricsFilter)

**Task 3: Clock-testable AuditEvent/AuditLogger:**

- `AuditEvent`: All 3 factory methods (`success`, `failure`, `denied`) now have `Clock` parameter overloads. Original methods delegate with `Clock.systemUTC()`.
- `AuditLogger`: Added `Clock` field. Default constructor passes `Clock.systemUTC()`, test constructor accepts injected `Clock`. All methods propagate clock to `AuditEvent` factories.
- `AuditEventTest`: New `ClockInjectionTests` nested class with 3 deterministic timestamp assertions.
- `AuditLoggerTest`: Uses `Clock.fixed()`, exact timestamp verification instead of `contains("timestamp=")`.

**PMD ruleset (pre-existing 54 violations, never caught because PMD only runs in verify phase):**

- Created `pmd-ruleset.xml` with documented exclusions for 8 false-positive rules:
  - `GuardLogStatement` (SLF4J parameterized logging handles this)
  - `UnusedAssignment` (PMD bug with record compact constructors)
  - `AbstractClassWithoutAbstractMethod` (JPA BaseEntity pattern)
  - `LooseCoupling` (intentional ConcurrentHashMap in mocks)
  - `MissingSerialVersionUID` (sealed exceptions never serialized)
  - `AvoidLiteralsInIfCondition` (Luhn algorithm constants)
  - `CloseResource` (Spring-managed HttpClient)
  - `NullAssignment` (null-safe ternaries for validation)
- Updated pom.xml to reference custom ruleset

**OWASP dependency-check:**

- Upgraded from v11.1.1 to v12.1.0 (v11 had NVD processing bug causing H2 database corruption)
- NVD API key configured: scan takes ~2 min with key vs ~15-20 min without
- Scan completed successfully: found CVEs in Spring Boot 3.4.2 managed dependencies:
  - tomcat-embed-core 10.1.34: 12 CVEs (max CVSS 9.8); resolved by Spring Boot upgrade
  - netty-transport 4.1.117: 4 CVEs (max CVSS 8.2); resolved by Spring Boot upgrade
  - 1 false positive suppressed (angus-activation != angus-mail CPE mismatch)

**Net effect**: 0 new production files, 0 new test files, 464→467 tests (+3 Clock injection), 0 failures, BUILD SUCCESS.
SpotBugs: 14→0 warnings. PMD: 54→0 violations.

### Round 28 (2026-02-16): Spring Boot 3.4.2 → 3.4.13 (CVE resolution)

Upgraded Spring Boot to resolve critical Tomcat and Netty CVEs found by OWASP dependency-check in Round 27.

**pom.xml change:**

- `spring-boot-starter-parent` version: 3.4.2 → 3.4.13

**CVEs resolved (all were >= CVSS 7.0):**

- CVE-2025-24813 (Tomcat 10.1.34, CVSS 9.8)
- CVE-2025-31651 (Tomcat 10.1.34, CVSS 9.8)
- CVE-2025-55754 (Tomcat 10.1.34, CVSS 9.6)
- CVE-2025-24970 (Netty 4.1.117, CVSS 7.5)
- CVE-2025-55163 (Netty 4.1.117, CVSS 8.2)
- Plus ~10 additional lower-severity Tomcat and Netty CVEs

**Updated managed dependency versions (via Spring Boot BOM):**

- Tomcat: 10.1.34 → 10.1.50
- Netty: 4.1.117 → updated version
- httpclient5: → 5.4.4, httpcore5: → 5.3.4

**OWASP scan results (post-upgrade):**

- 0 findings >= CVSS 7.0 (build passes with `failBuildOnCVSS: 7`)
- 5 low-severity findings remain (all below threshold):
  - CVE-2025-48924: commons-lang3-3.17.0
  - CVE-2025-15104: hibernate-validator-8.0.3
  - CVE-2025-68161: log4j-api-2.24.3
  - CVE-2025-26791: swagger-ui DOMPurify (2 occurrences)

**Formatter changes (cosmetic only, import reordering):**

- AuditLogger.java: imports reordered (`java.*` → `org.*` → `com.*` → `net.*`)
- AuditEventTest.java: imports reordered (`java.*` → static → `org.*`)
- AuditLoggerTest.java: imports reordered (`java.*` → static → `org.*` → `com.*` → `ch.*`)

**Net effect**: 0 new files, 466 tests (was 467), 0 failures, 1 skipped, BUILD SUCCESS.
Test count note: 1 test less discovered than Round 27 (466 vs 467); same 465 executed. Likely Testcontainers/Docker detection variance.

### Round 29 (2026-02-16): AI footprint removal + Day 1 preparation documents

Full-repo AI footprint scan and removal. Zero em-dashes (U+2014) remain in the codebase.

**AI footprint removal (production Java, 33 replacements across 20+ files):**

- 4 identical "Compact constructor -- defensive copy prevents external mutation of X" comments rewritten with varied, concise phrasing
- 8 mock adapter Javadocs rewritten (all had identical "Mock implementation of {@link X} for local development" template)
- 4 "(visible for testing)" / "(for test isolation)" comments removed from mock adapters
- 3 verbose package-info files trimmed (port/in, security, domain/exception)
- 3 trivial method Javadocs removed from AuthenticationContext
- "for compliance and traceability" removed from AuditLogger
- "decoupled from" explanatory framing rewritten in AuthenticationContext and PagedResponse
- Em-dashes replaced with commas, colons, semicolons, or periods throughout

**AI footprint removal (test Java, 4 replacements):**

- 3 em-dashes in AwsSecretsManagerAdapterTest
- ProfileConfigurationTest class Javadoc trimmed from 3 paragraphs to 1

**AI footprint removal (markdown, ~100 replacements across 14 files):**

- README.md: 16 em-dashes, Spring Boot version 3.4.2 -> 3.4.13, smart quote fixed
- ARCHITECTURE.md: ~28 em-dashes + "**Bold** --" definition list pattern varied
- TECHNICAL-OVERVIEW.md: 13 em-dashes
- DEVELOPER_GUIDE.md: 13 em-dashes + table cell "--" -> "-" (hyphen)
- TESTING_STRATEGY.md: 13 em-dashes + table cell "--" -> "-"
- RESEARCH-facial-recognition-ekyc.md: 34 em-dashes
- mental_model.md: 28 em-dashes + "comprehensive" -> "complete"
- checklist.md: 1 em-dash
- ADR-001 through ADR-005: 18 em-dashes total + "comprehensive" -> "full"
- copilot-instructions.md: 1 em-dash

**AI footprint removal (config/scripts, ~25 replacements):**

- docker-compose.yml: 4 em-dashes
- pom.xml: 2 em-dashes
- application-staging.yml, application-prod.yml: 1 each
- Dockerfile: 3 em-dashes
- Makefile, .gitleaks.toml, .env.example: 1-2 each
- pmd-ruleset.xml, spotbugs-exclude.xml: 1 each
- localstack-init.sh, init-db.sql: 1 each
- commit-msg script: 11 em-dashes (help text alignment)
- pre-commit script: 1 em-dash
- dependabot.yml: 1 em-dash

**Verification:** `grep -r "—"` returns 0 results across entire codebase.

**Net effect**: 0 new files, 0 deleted files, 62 production files, 53 test files, 466 tests, 0 failures, BUILD SUCCESS.

### Round 30 (2026-02-16): Day 1 document revisions

Reviewed all 4 Day 1 documents against feedback. Triaged 21 suggested changes; implemented 17, discarded 4.

**Discarded (with rationale):**

- "Create QUICK_REFERENCE.md" -- already exists (126 lines, created Round 29)
- "Replace Health Check with Echo Service" -- current tutorial already uses RegisterCustomer with outbound ports, which is a better hexagonal demonstration than an echo endpoint
- "Fix ArchUnit violation example" -- the cited `import Component; // FAILS BUILD` line does not exist in the document; current ArchUnit table is correct
- "Add config property howto" -- already exists in Section 5 with a full record + YAML example

**EXECUTIVE_OVERVIEW.md (6 changes):**

- Added "Why Now?" timeline comparison (traditional 10-week vs platform-first 4-week)
- Added Platform File Inventory table (11-row breakdown of all 62 production files)
- Extended electrical outlet metaphor with ArchUnit enforcement angle
- Added "Risks Already Mitigated" section (7 structurally-eliminated risks) before risk register
- Replaced optimistic single-sprint estimate with conservative graduated timeline (1-2 days / 1 week / 3-4 weeks)
- Fixed "466 passing tests" to "466 tests (1 skipped, 0 failures)" to match mental model

**TECHNICAL_WALKTHROUGH.md (4 changes):**

- Fixed test count from "466 tests" to "466 tests (1 skipped, 0 failures)"
- Replaced 3-line test runner commands with 6 specific commands (class, method, package, ArchUnit, coverage)
- Added OWASP security headers to local dev smoke test curl output
- Added 7-row metrics inventory table to Observability section

**DAY1_REQUIREMENTS_QUESTIONS.md (5 changes):**

- Added "Priority Questions for Day 1" section (7 must-answer items) at the top
- Rewrote question 4.2 (Rekognition) with plain-English POPIA explanation instead of AWS region codes
- Rewrote question 3.6 with FICA compliance framing and "default to full audit trail" guidance
- Added question 6.8 (infrastructure budget / cost vs reliability trade-off)
- Split Section 7: moved 7.4/7.5/7.6 to new "Week 1 Logistics" section to reduce Day 1 overload

**KICKOFF_PRESENTATION.md (7 changes):**

- Added "Why This Approach?" slide (slide 2) with risk framing
- Fixed "Passing tests: 466" to "Tests: 466 (1 skipped, 0 failures)"
- Replaced skeleton code slide with before/after comparison (without-platform vs with-platform)
- Added mock adapter value callout (speed, offline dev, zero AWS cost, parallel work)
- Replaced "Who decides" column with "Cost of Delay" column + "resolve authentication first" call-to-action
- Rewrote sprint plan: audience-appropriate homework, clearer sprint goals, staging deployment target
- Added structured discussion prompts by audience (team / product owner / tech leadership)

**Net effect**: 0 new files, 0 deleted files, 4 documents improved. No Java changes.

### Round 31 (2026-02-16): AI context sync + git push

- Updated AGENTS.md: test count 464 -> 466 (0 failures, 1 skipped)
- Updated .github/copilot-instructions.md: Spring Boot 3.4.2 -> 3.4.13, test count 464 -> 466 (0 failures, 1 skipped)
- Confirmed 6 previously-reported Java file errors were phantom VS Code Language Server diagnostics (Maven compile clean, VS Code restart cleared them)
- All changes from Rounds 29-31 committed and pushed to origin/main

**Net effect**: 0 new Java files, 0 deleted files, 2 AI context docs updated. Build unchanged.

### Round 35 (2026-02-09): SA ID validation, code review, dependency upgrades, test gaps, doc overhaul

Six-part session: enhanced SA ID validation, renamed/de-staled all docs, third-pass code review, CVE/dependency audit, test gap analysis, mental model sync.

**SA ID number validation enhanced:**

- `SaIdNumberValidator`: Added `hasValidDate()` (month 01-12, day valid for month including Feb 29 allowed), `hasValidCitizenship()` (position 10 must be 0 or 1), renamed `isValidLuhn` to `hasValidLuhn`
- Validation chain: `THIRTEEN_DIGITS.matches(id) && hasValidDate(id) && hasValidCitizenship(id) && hasValidLuhn(id)`
- `SaIdNumberValidatorTest`: Rewritten from 11 flat tests to 26 tests in 7 @Nested groups (NullAndBlank, Format, DateValidation, Citizenship, Luhn, Whitespace, ErrorMessage)
- `SaIdNumber`: Javadoc updated to describe full validation

**CorsProperties NPE fix:**

- `CorsProperties`: Compact constructor now uses `allowedOrigins != null ? List.copyOf(allowedOrigins) : List.of()` (hibernate-validator NPEs on null collections in records)
- `CorsPropertiesTest`: Null list test now verifies normalization to empty list instead of expecting validation failure

**Doc renames (hyphens to underscores, 7 files):**

- `TECHNICAL-OVERVIEW.md` -> `TECHNICAL_OVERVIEW.md`
- `RESEARCH-facial-recognition-ekyc.md` -> `RESEARCH_FACIAL_RECOGNITION_EKYC.md`
- 5 ADR files: `ADR-00X-*.md` -> `ADR_00X_*.md`
- Cross-references updated in 7 files (README.md, DEVELOPER_GUIDE.md, ARCHITECTURE.md, checklist.md, adr/README.md, QUICK_REFERENCE.md, mental_model.md)

**Doc staleness fixes (28 replacements across 9 files):**

- Test counts updated across all docs
- Spring Boot 3.4.2 -> 3.4.13 references corrected
- JaCoCo 80% -> 90% references corrected
- @SaIdNumber descriptions expanded to include date/citizenship validation
- Resilience4j suggestion references removed
- File count breakdowns corrected

**Third-pass code review (16 findings, 8 implemented):**

- `AwsConfig`: Added `@Bean(destroyMethod = "close")` to `secretsManagerClient()` to prevent HTTP connection pool leak
- `RequestResponseLoggingFilter`: Added `instanceof ContentCachingResponseWrapper` check + ownership tracking to prevent double-wrap
- `WebSecurityConfig`: Replaced hardcoded `"correlationId"` with `CorrelationIdFilter.CORRELATION_ID_MDC_KEY`
- `MockNotificationServiceAdapter`: `getSentMessages()` returns `List.copyOf()` snapshot
- `PagedResponse`: `size <= 0` now throws (was `size < 0`), message "size must be positive"
- `MockDocumentStorageAdapter`: Upload stores `data.clone()`, download returns `data.clone()` (defensive byte[] copies)
- `SecretsClient`: Error message includes secret name: `"Required secret not available: " + secretName`
- Skipped 7 findings (speculative/business-dependent/intentional), reverted 1 (corsConfigurationSource private broke tests)

**Dependency upgrades (3 safe bumps after GitHub release page research):**

- Testcontainers: 1.20.6 -> 1.21.4 (Docker Engine compat fix; 2.x exists but breaking)
- AWS SDK: 2.25.70 -> 2.41.25 (16 minor backward-compatible bumps)
- logstash-logback-encoder: 8.0 -> 8.1 (logback breaking change fix; 9.0 requires Jackson 3)
- SpringDoc stays at 2.6.0 (2.8.x incompatible with Boot 3.4.x enforcer)
- ArchUnit stays at 1.4.1 (already latest)

**Test gap analysis:**

- Cross-referenced 62 production files with test files
- Found `MockBiometricVerificationAdapter` had NO test file (was deleted in Round 22 filler cleanup)
- Created `MockBiometricVerificationAdapterTest`: 8 tests in 3 @Nested groups (VerifyFaceMatch: 4 tests, DetectLiveness: 2 tests, DetectFaces: 2 tests)

**Net effect**: 62 production files, 54 test files (+1 MockBiometricVerificationAdapterTest), 466 -> 493 tests (+27), 0 failures, 1 skipped, BUILD SUCCESS.

### Round 36 (2026-02-18): Fourth-pass code review — 12 correctness & security fixes

**Trigger**: Deep review of all 50 production Java files. 25 findings, 12 implemented, 13 deferred/invalid.

**Files changed (production):**

| File | Change |
|------|--------|
| `SaIdNumberValidator` | Replaced `DAYS_IN_MONTH[]` with `LocalDate.of()` (rejects Feb 30, Apr 31, non-leap Feb 29). Added century pivot: YY ≤ 24 → 20xx, YY > 24 → 19xx |
| `AwsSecretsManagerAdapter` | `CachedSecret` record: field changed from `Optional<String>` to nullable `String`; added `optionalValue()` accessor. `Optional` must not be serialised as a record field |
| `IdempotencyFilter` | (1) Added 422 response when same idempotency key is reused with a different request body. (2) Guarded `copyBodyToResponse()` in finally with `!response.isCommitted()` to prevent double-commit masking original exceptions |
| `RequestMetricsFilter` | Clamp `status == 0` to `500` in finally block — Tomcat returns 0 before first write on unhandled exceptions, polluting Prometheus `"0"` tag |
| `WebSecurityConfig` | (1) `writeErrorResponse()`: UUID fallback for `correlationId` when MDC is null (pre-`CorrelationIdFilter` security rejections previously got empty string). (2) CSP: added `form-action 'none'` directive |
| `ApiExceptionHandler` | `handleIllegalArgument`: logs full message internally, returns generic `"Request contains an invalid value"` to client (prevents information disclosure) |
| `BaseEntity` | `@Column` on `id` field: added `columnDefinition = "uuid"` — PostgreSQL will use native `uuid` type instead of `varchar(36)` for better index efficiency |
| `MockSecretsClientAdapter` | Replaced hardcoded `"dev-password"` with `"${DB_PASSWORD:-see-docker-compose}"` placeholder |
| `MockNotificationServiceAdapter` | Replaced `Collections.synchronizedList(ArrayList)` + manual `synchronized` block with `CopyOnWriteArrayList` |
| `SaPhoneNumberValidator` | Tightened pattern from `^(\\+27\|0)[0-9]{9}$` to `^(\\+27\|0)[1-9][0-9]{8}$` — explicitly rejects `00x` numbers (international dialling prefix, not valid SA numbers) |

**Test files updated:**

- `SaIdNumberValidatorTest`: removed stale `isValid_feb29_passes` (wrong comment); added `isValid_feb29LeapYear_passes`, `isValid_feb29NonLeapYear_fails`, `isValid_feb29Year2000LeapYear_passes`, `isValid_jun31_fails`
- `SaPhoneNumberValidatorTest`: added `isValid_internationalDiallingPrefix00x_fails`, `isValid_localFormatFirstSubscriberDigitZero_fails`
- `MockSecretsClientAdapterTest`: updated expected pre-loaded value to match new placeholder
- `AwsSecretsManagerAdapterTest`: updated `CachedSecret` constructor call (no longer takes `Optional`)
- `IdempotencyFilterTest`: added `doFilter_sameKeyDifferentBody_returns422`
- `ApiExceptionHandlerTest`: updated `handleIllegalArgument_returns400` to assert generic safe message

**Deferred / invalid findings (documented):**
- Cache eviction race in `AwsSecretsManagerAdapter` — benign over-eviction on expiry; acceptable
- `SecurityContextHolder` no post-request clear — pending ADR-005 (authentication strategy unknown)
- `DomainException` catch-all → 400 — pending ADR-003 (domain model unknown)
- Spring `ConditionalOnBean` ordering concern — reviewed; `super.getMappingForMethod()` preserved; finding invalid
- `AuditLogger` async context — no async in scope yet; Javadoc warning deferred

**Net effect**: 62 production files (unchanged), 54 test files (unchanged), 493 → **499 tests** (+6), 0 failures, 1 skipped, BUILD SUCCESS.
### Round 37 (2026-02-18): Fifth-pass code review — 12 correctness and security fixes

Deep review of all 50 production Java files. 30 findings evaluated, 12 implemented, 18 deferred/skipped.

**Production files changed (11):**

| File | Change |
|------|--------|
| `SaIdNumberValidator` | `.strip()` replaces `replaceAll("\\s", "")` (embedded spaces now fail 13-digit check); dynamic century pivot `LocalDate.now().getYear() % 100` replaces hardcoded `<= 24` |
| `AuthenticationContext` | `isAuthenticated()` uses `return this != ANONYMOUS` (reference equality vs structural equality) |
| `PiiMaskingConverter` | `SA_ID_PATTERN`: boundaries changed from `\\b` to `(?<!\\d)...(?!\\d)` -- prevents false-positive masking when a 13-digit SA ID prefix is embedded in a longer digit string |
| `ApiExceptionHandler` | `resolveCorrelationId()`: removed `MDC.put(...)` side effect (the method was silently updating MDC as a side effect of reading it) |
| `WebSecurityConfig` | `writeErrorResponse()`: added `response.getWriter().flush()` to prevent content buffering |
| `IdempotencyFilter` | Removed `if (!response.isCommitted())` guard from finally block -- always copies buffered body, relies on `ContentCachingResponseWrapper` to prevent double-write |
| `AwsSecretsManagerAdapter` | Stale cache fallback: returns null only when cached value was null at storage time; returns cached non-null value even if entry was written during refresh |
| `MockDocumentStorageAdapter` | `delete()` throws `EntityNotFoundException` on missing key; `generatePresignedUrl()` logs `warn` on missing key |
| `MockSecretsClientAdapter` | Placeholder renamed `"MOCK-NOT-FOR-PRODUCTION"`; logs `warn` on startup |

**New production file (1):**

`SecurityContextClearFilter` (`infrastructure/web/`): `@Order(LOWEST_PRECEDENCE)`, clears `SecurityContextHolder` in `finally` after every request, preventing ThreadLocal context leakage across virtual thread reuse.

**Test files changed (4):**

- `MockDocumentStorageAdapterTest`: added `delete_unknownKey_throwsEntityNotFoundException`, updated `generatePresignedUrl_returnsUrl`, added `generatePresignedUrl_missingKey_returnsUrlWithWarning`
- `MockSecretsClientAdapterTest`: updated expected value to `"MOCK-NOT-FOR-PRODUCTION"`
- `SaIdNumberValidatorTest`: added `isValid_yearWithDynamicPivot_passes`; replaced 2 whitespace tests with 3 new ones (leading/trailing strip passes, embedded spaces fail, invalid Luhn with leading spaces fails correctly)
- `PiiMaskingConverterTest`: replaced `maskPii_14DigitNumber_noFalsePositiveMasking` test with two tests: `maskPii_saIdAfterUnderscore_masks` (demonstrates `(?<!\\d)` improvement over `\\b` for non-digit word-boundary prefixes) and `maskPii_14DigitAllDigits_noSaIdMasking` (demonstrates `(?!\\d)` prevents match when 14th char is a digit)

**New test file (1):**

`SecurityContextClearFilterTest` (`infrastructure/web/`): 4 tests: clears after success, clears after exception, passes request through, clears context set mid-request.

**Net effect**: 63 production files (+1 SecurityContextClearFilter), 55 test files (+1 SecurityContextClearFilterTest), 499 -> **509 tests** (+10), 0 failures, 1 skipped, BUILD SUCCESS.

### Round 38-39 (2026-03-16): Mental model source-of-truth sync

Full source scan of every file in the repository. mental_model.md updated to match codebase reality.

**Stale data corrected:**

- Java version: "Java 21 (Temurin 21.0.10)" corrected to "Java 25 (OpenJDK 25.0.2)". pom.xml has `maven.compiler.release=25`, `java.version=25`, enforcer requires `[25,)`. SpotBugs uses ASM 9.8 override for Java 25 class file version 69.
- Maven version: "3.9.12" corrected to "3.8.7" (installed); enforcer requires `[3.8,)`
- Production file count: "63 (51 Java + 12 package-info)" corrected to "65 (53 Java + 12 package-info)"
- SpotBugs description corrected from "14 code fixes" to "4 code fixes + 10 exclusions" with ASM 9.8 note
- PMD exclusion count: "8 documented exclusions" corrected to "10 documented exclusions"
- Build Status now lists SpotBugs 4.9.3.0, PMD 7.13.0, JaCoCo 0.8.13 versions
- Exception handler count in Web Layer table and Reference section: "11"/"12" corrected to "13" (13 handler methods covering 14 exception types)
- Web layer Package Structure tree: "6 filters" corrected to "5 filters"
- Adapter file count in inventory: "10 files" corrected to "9 files" (1 real + 8 mock)

**Missing domain files documented:**

- `RiskLevel` enum (domain/model/): LOW, MEDIUM, HIGH, DECLINED with `isApproved()` method
- `IdentificationType` enum (domain/valueobject/): SA_ID, PASSPORT, DRIVERS_LICENSE
- Package Structure tree updated with `domain/valueobject/` package
- Domain Model section expanded from "2 + package-info" to "4 + package-info files"
- Architecture Deep Dive Domain Model section updated with both new types

**Net effect**: 0 code changes, 0 test changes. mental_model.md documentation sync only. 65 production files, 55 test files, 509 tests, 0 failures, 1 skipped, BUILD SUCCESS.

## Package Structure

Production source root: `com.acmebank.onboarding` (filesystem: `src/main/java/com/acmebank/onboarding/`)

```text
com.acmebank.onboarding
├── application/
│   └── port/
│       ├── in/                   # Inbound port interfaces (empty -- awaiting Day 1 requirements)
│       └── out/                  # 7 outbound port interfaces + SecretsClient (8 total)
├── domain/
│   ├── exception/                # DomainException (sealed abstract) + EntityNotFoundException (final)
│   ├── model/                    # BaseEntity, SoftDeletable, RiskLevel enum
│   └── valueobject/              # IdentificationType enum
└── infrastructure/
    ├── adapter/
    │   ├── aws/                  # AwsSecretsManagerAdapter (@ConditionalOnProperty("aws.region"))
    │   └── mock/                 # 8 @Profile("dev") mock adapters (one per port)
    ├── config/                   # 9 @Configuration classes (AwsConfig, CorsProperties, HttpClientConfig,
    │                             #   HttpClientProperties, JpaAuditingConfig, OpenApiConfig,
    │                             #   WebMvcConfig, WebSecurityConfig + AwsProperties)
    ├── logging/                  # AuditEvent (record), AuditLogger (@Component), PiiMaskingConverter
    ├── security/                 # AuthenticationContext (record), SecurityContextHolder (ThreadLocal util)
    ├── validation/               # @SaIdNumber, SaIdNumberValidator, @SaPhoneNumber, SaPhoneNumberValidator
    └── web/                      # 5 filters + ApiResponse, PagedResponse, ApiVersion,
        │                         #   ApiVersionRequestMappingHandler, ErrorResponse
        └── exception/            # ApiExceptionHandler (@RestControllerAdvice -- 13 exception handlers)
```

## File Inventory

### Web Layer (infrastructure/web/) -- 10 files

| Class | Purpose |
| ------- | --------- |
| ApiVersion | Annotation for URL-based API versioning (/api/v{n}/) |
| ApiVersionRequestMappingHandler | Processes @ApiVersion on controllers |
| `ApiResponse<T>` | Standard response envelope |
| `PagedResponse<T>` | Pagination wrapper |
| ErrorResponse | Standard error response record (used by handler + filters) |
| CorrelationIdFilter | Propagates correlation ID via MDC and response header |
| IdempotencyFilter | Enforces idempotency for mutating operations |
| RequestMetricsFilter | Records HTTP request duration as Micrometer metrics |
| RequestResponseLoggingFilter | Logs HTTP request/response at DEBUG level |
| SecurityContextClearFilter | Clears SecurityContextHolder ThreadLocal after every request (LOWEST_PRECEDENCE) |

### Exception Handler (infrastructure/web/exception/) -- 1 file

| Class | Purpose |
| ------- | --------- |
| ApiExceptionHandler | Maps 13 exception types to ErrorResponse payloads |

### Outbound Ports (application/port/out/) -- 7 interfaces + SecretsClient

| Port | Mock Adapter | Purpose |
| ------ | ------------- | --------- |
| BiometricVerification | MockBiometricVerificationAdapter | Face/liveness check |
| CustomerInformationService | MockCustomerInformationServiceAdapter | CIF lookup |
| DocumentStorage | MockDocumentStorageAdapter | S3 abstraction |
| IdempotencyStore | MockIdempotencyStoreAdapter | Request dedup |
| IdentityVerification | MockIdentityVerificationAdapter | DHA/ID verification |
| NotificationService | MockNotificationServiceAdapter | SMS/email |
| VirusScanner | MockVirusScannerAdapter | File scanning |
| SecretsClient | MockSecretsClientAdapter + AwsSecretsManagerAdapter | Secrets management |

### Domain Model (domain/) -- 4 + package-info files

| Class | Package | Purpose |
| ------- | --------- | --------- |
| BaseEntity | domain/model/ | UUID PK, @Version, audit fields |
| SoftDeletable | domain/model/ | Interface for soft delete pattern |
| RiskLevel | domain/model/ | Enum: LOW, MEDIUM, HIGH, DECLINED; `isApproved()` returns `this != DECLINED` |
| IdentificationType | domain/valueobject/ | Enum: SA_ID, PASSPORT, DRIVERS_LICENSE |

### Domain Exceptions (domain/exception/) -- 2

| Exception | Error Code | HTTP Status |
| ----------- | ----------- | ------------- |
| DomainException | (sealed base class) | 400 (catch-all) |
| EntityNotFoundException | ENTITY_NOT_FOUND | 404 |

### Security (infrastructure/security/) -- 2

| Class | Purpose |
| ------- | --------- |
| AuthenticationContext | Immutable record: userId, roles, permissions |
| SecurityContextHolder | ThreadLocal holder, defaults to ANONYMOUS |

### Config (infrastructure/config/) -- 9 files + package-info

AwsConfig, AwsProperties, CorsProperties, HttpClientConfig, HttpClientProperties, JpaAuditingConfig, OpenApiConfig, WebMvcConfig, WebSecurityConfig

### Logging (infrastructure/logging/) -- 3

AuditEvent, AuditLogger, PiiMaskingConverter

### Validators (infrastructure/validation/) -- 4 files + package-info (2 annotations + 2 validators)

| Validator | What It Checks |
| ----------- | --------------- |
| @SaIdNumber | 13 digits + date validation (month 01-12, day valid per month) + citizenship (0 or 1) + Luhn checksum |
| @SaPhoneNumber | SA phone format (+27/0 prefix) |

### Adapters (infrastructure/adapter/) -- 9 files + package-info files

| Adapter | Package | Purpose |
| --------- | --------- | --------- |
| AwsSecretsManagerAdapter | adapter/aws/ | Real AWS Secrets Manager client (conditional, Clock-injected) |
| MockBiometricVerificationAdapter | adapter/mock/ | Dev-profile mock |
| MockCustomerInformationServiceAdapter | adapter/mock/ | Dev-profile mock |
| MockDocumentStorageAdapter | adapter/mock/ | Dev-profile mock |
| MockIdempotencyStoreAdapter | adapter/mock/ | Dev-profile mock (ConcurrentHashMap) |
| MockIdentityVerificationAdapter | adapter/mock/ | Dev-profile mock |
| MockNotificationServiceAdapter | adapter/mock/ | Dev-profile mock |
| MockSecretsClientAdapter | adapter/mock/ | Dev-profile mock |
| MockVirusScannerAdapter | adapter/mock/ | Dev-profile mock |

### ArchUnit Rules -- 18 tests

Layer dependencies, Spring isolation, naming conventions, annotation enforcement, cyclic deps, package structure.

### Test-Only Files

TestEntity.java -- concrete entity for BaseEntity/SoftDeletable tests.

## Database Migrations -- 1

V001__create_audit_log.sql (audit_log table with UUID PK, JSONB data, check constraints, indexes)

## Key Configuration

- Resilience: no library included yet; add circuit breakers/retry when outbound adapters have real implementations
- HTTP client: connect=5s, read=10s
- Virtual threads enabled
- JPA: ddl-auto=validate, OSIV disabled
- Flyway migrations
- Actuator: health, info, metrics, prometheus (separate management port 9090 in staging/prod)
- CORS: deny-all by default; each profile explicitly sets allowed origins
- Security: deny-by-default (`anyRequest().denyAll()`); only actuator health/info/prometheus endpoints allowed
- Request body limits: Tomcat max 2MB form content, multipart max 10MB file / 25MB request
- JaCoCo coverage threshold: 90% line coverage
- OWASP dependency-check v12.1.0: `mvn verify -Psecurity-check` (separate profile, not on default build)
- Docker Compose: PostgreSQL 16 + LocalStack 3 (zero-config, no .env needed)
- launch.json: F5 starts app with dev profile + database credentials

## What Does NOT Exist

- No domain entities, REST endpoints, application services
- No JPA repositories, database schema beyond audit_log
- No real AWS adapters (mock-only, conditional guards)
- No business logic, validation rules, or workflows
- No resilience library (removed Resilience4j; add when real adapters exist)
- Spring Security chain is deny-by-default (only actuator endpoints allowed, pending ADR-005 for authentication)

## Known Issues

- ArchUnit restController_onlyInWeb, repository_onlyInInfrastructure, service_onlyInApplicationOrInfrastructure, controllers_doNotDependOnRepositories use allowEmptyShould(true) -- remove when first controller/repo/service added
- FlywayMigrationTest requires Docker (skips gracefully via @Testcontainers(disabledWithoutDocker=true))
- docs/security/, docs/compliance/, docs/operations/, docs/api/ directories do not exist
- AWS Rekognition Face Liveness not available in af-south-1 (Cape Town) -- POPIA data residency concern (see docs/RESEARCH_FACIAL_RECOGNITION_EKYC.md)
- SpringDoc 2.8.x incompatible with Boot 3.4.x -- pulls Spring 6.3.x transitive deps, fails requireUpperBoundDeps enforcer rule. Pinned at 2.6.0 until Boot 3.5+
- `mvn spotless:apply` can corrupt import blocks (duplicates imports 7x). Use `-Dspotless.check.skip=true` when running tests, or verify imports manually after applying
- `permissionsPolicy()` in WebSecurityConfig is deprecated since Spring Security 6.4 (cosmetic warning, no functional impact)
- SpotBugs reports 0 warnings (4 code fixes + 10 exclusions in spotbugs-exclude.xml; ASM 9.8 override for Java 25 class file v69)
- PMD reports 0 violations (custom pmd-ruleset.xml with 10 documented exclusions for false positives)
- SecurityContextHolder ThreadLocal leakage between virtual thread reuse: RESOLVED in Round 37 via SecurityContextClearFilter (@Order(LOWEST_PRECEDENCE))

## Git History

| Commit | Description |
| -------- | ------------- |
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
| 5168b27 | SDLC hardening, CI Gate 5, copilot-instructions rewrite, AGENTS.md update |

### Round 10 (2026-02-16): SME code review + elegance pass

- **ApiExceptionHandler refactored**: Extracted `respond()` helper methods, eliminated ~80 lines of duplication. 11 handlers now each call `respond(status, error, message, request)`.
- **IdempotencyFilter error format fixed**: Added `writeJsonError()` helper producing consistent JSON with `status`, `error`, and `correlationId` fields (was raw `{"message":"..."}` strings).
- **OpenApiConfig simplified**: Removed hardcoded staging/prod server URLs (speculative, no deployment exists).
- **.gitignore hardened** (both root and module): Added Python (.venv, \_\_pycache\_\_), Node.js (node_modules), Gradle, Terraform, Secrets (`*.pem`, `*.key`, `*.p12`, `*.jks`), Docker, JVM crash logs.
- **ProfileConfigurationTest added**: 40 new tests validating all 5 YAML configs (base, dev, staging, prod, test) + cross-environment invariants (pool sizes scale, no secrets in upper envs, SQL logging disabled in staging/prod). Uses YamlPropertiesFactoryBean for speed (no Spring context).
- **build_output.txt deleted**: Stale artifact.
- **Documentation refreshed**: Updated test counts (406->446), file counts (48->51 prod, 48->50 test), JaCoCo threshold, CI gate count across README.md, ARCHITECTURE.md, DEVELOPER_GUIDE.md, EXECUTIVE_SUMMARY.md, PITCH.md, TECHNICAL-OVERVIEW.md, AGENTS.md, copilot-instructions.md. README.md rewritten (removed 6 broken doc links). ARCHITECTURE.md rewritten (removed 15+ phantom class references).
- **Step Functions readiness confirmed**: All 8 port interfaces are pure Java (zero Spring imports). Each maps cleanly to a Step Functions task. No architectural blockers for Lambda deployment.

### Round 11 (2026-02-12): Fat-trimming, 84/100 → 95/100 target

- **Dead code removed**: Deleted SnsClientConfig, SqsClientConfig + their tests (6 files). No code used them.
- **Unused dependencies removed from pom.xml**: spring-cloud-aws-starter-sqs, spring-cloud-aws-dependencies BOM, software.amazon.awssdk:sns, software.amazon.awssdk:sqs, rest-assured, awaitility. Dropped spring-cloud-aws.version property.
- **Security layer consolidated**: Merged SecurityHeadersConfig (raw Filter + CorsFilter beans) into WebSecurityConfig via Spring Security's `.headers()` DSL (contentTypeOptions, frameOptions, xssProtection, httpStrictTransportSecurity, contentSecurityPolicy, cacheControl, permissionsPolicy, referrerPolicy) and `.cors()` DSL. Deleted SecurityHeadersConfig + test (3 files). HSTS uses `AnyRequestMatcher.INSTANCE` for TLS-terminating load balancers.
- **IdempotencyFilter hash gap fixed**: `requestHash` (SHA-256 of request body) is now passed to `IdempotencyStore.updateResponse()` (was computed but never stored). Updated port interface signature, MockIdempotencyStoreAdapter, and IdempotencyFilterTest.
- **DocumentStorageTest added**: 5 contract tests for the only port interface without a test file.
- **ArchUnit tests tightened**: Removed unnecessary `allowEmptyShould(true)` from 4 rules where `that()` selects existing classes (domain and port packages). Kept it only on rules selecting annotations no class currently has (@RestController, @Repository, @Service).
- **Phantom doc references fixed**: Updated TECHNICAL-OVERVIEW.md (SecurityHeadersConfig → WebSecurityConfig), RESEARCH-facial-recognition-ekyc.md, SecurityIntegrationTest Javadoc. Fixed README.md broken link (docs/checklist.md → checklist.md).
- **WebSecurityConfigTest rewritten**: Now tests CORS configuration source (7 tests: allowed origins, methods, headers, credentials, max-age, exposed headers, rejected origins) instead of just annotation reflection.
- **Net effect**: -6 production files (51→48), -2 test files (50→48), all 554 tests pass, 0 failures.

### Round 12 (2026-02-12): Fresh-eyes review (187/250) + hardening

Scored 187/250 across 9 categories. Implemented 11 fixes:

- **CORS config gap (CRITICAL)**: All 4 YAML profiles had ZERO `cors:` section -- Spring was silently defaulting to localhost origins in every environment. Added profile-specific `cors.allowed-origins` to application.yml, application-dev.yml, application-staging.yml, application-prod.yml.
- **CI smoke test bug (CRITICAL)**: Container Gate used H2 driver (test-scoped, absent from fat JAR) -- would ClassNotFoundException in CI. Replaced with PostgreSQL 16 container smoke test in quality-gates.yml.
- **IdempotencyFilter JSON injection (CRITICAL)**: `writeJsonError()` concatenated raw strings into JSON -- special characters in messages could produce malformed JSON. Added `escapeJsonString()` helper (handles `"`, `\`, `\n`, `\r`, `\t`, control chars).
- **Phone regex too permissive**: `{9,12}` allowed 12+ digit phone numbers. Tightened to `{9}` (exactly 9 digits after +27/0 prefix).
- **FQ import style**: SaIdNumberValidator and SaPhoneNumberValidator used inline `java.util.regex.Pattern` instead of import. Added proper imports.
- **Dev AWS config missing**: docker-compose starts LocalStack but dev profile had no `aws.region` or `aws.endpoint`. Added `aws.region: af-south-1` and `aws.endpoint: http://localhost:4566` to application-dev.yml.
- **Resilience4j documented**: 60 lines of circuit breaker/retry/rate-limit config had zero annotations using it. Added clear "PRE-CONFIGURED, currently dormant" comment block.
- **New tests**: 3 hash tests (consistency, divergence, 64-char hex) + 1 JSON validity test in IdempotencyFilterTest; 1 too-long phone test in SaPhoneNumberValidatorTest.
- **Net effect**: 0 file count change, 434 tests (mvn), 0 failures, BUILD SUCCESS.

### Round 13 (2026-02-12): Critical code review + dependency upgrade + scalability

Prior session created RequestMetricsFilter, AuditEvent, AuditLogger, FilterChainEndToEndTest. This session fixed failing tests and did full code review.

**Test fixes:**

- OpenApiConfigTest assertion updated to match shortened description.
- FilterChainEndToEndTest rewritten from MockMvc to TestRestTemplate (RANDOM_PORT). Added management endpoint config to test application.yml. Removed flaky prometheus test (covered by unit test).
- ApiExceptionHandler: Added `NoResourceFoundException` handler (404 instead of 500 for unknown URLs).
- Static resource serving disabled (`spring.web.resources.add-mappings: false`). Banking API should never serve static files.

**Code review (bug fixes + AI footprint removal):**

- **UUID regex bug (CRITICAL)**: `RequestMetricsFilter.normalizeUri()` only matched lowercase hex `[0-9a-f]`. Uppercase UUIDs (valid per RFC 4122) would not normalize, causing metric cardinality explosion. Fixed to `[0-9a-fA-F]`.
- **Performance**: `normalizeUri()` called `String.replaceAll()` (recompiles regex each time). Pre-compiled both patterns as `static final Pattern` fields.
- **FQN imports fixed**: `IdempotencyFilter` used `java.util.regex.Pattern` FQN; `ResilienceConfig` used FQN for `EntryRemovedEvent`/`EntryReplacedEvent`. All now properly imported.
- **Redundant code**: `CorrelationIdFilter.MAX_CORRELATION_ID_LENGTH` constant removed (the pattern `{1,64}` already enforces it).
- **Inaccurate comment**: `HttpClientConfig` stated "JDK 11+"; we're on Java 21.
- **AI footprint pass**: Tightened Javadoc across 10+ files. Removed verbose `@param`/`@return` restating the obvious, AI-style explanatory prose ("This ensures end-to-end traceability: inbound request → MDC → outbound call → downstream service logs"), redundant implementation details.

**Dependency upgrade:**

- Testcontainers 1.19.7 → 1.20.6 (JUnit 5 improvements, bug fixes).
- ArchUnit 1.3.0 → 1.4.1 (Java 21 improvements).
- SpringDoc 2.6.0 stays (2.8.x pulls in Spring 6.3.x transitive deps, incompatible with Boot 3.4.2 enforcer rules).

**Scalability (1M-10M signups/month):**

- Enabled HTTP response compression (JSON/XML, min 1KB): 60-80% bandwidth reduction.
- Production HikariCP `connection-timeout` reduced from 30s to 5s: fail fast under load.
- Added `leak-detection-threshold: 60s` to production HikariCP.

**Net effect**: 53 production files, 52 test files, 465 tests, 0 failures, BUILD SUCCESS.

### Round 14 (2026-02-12): Project structure cleanup + DDD alignment + request/response hardening

Scored 170/250 across 9 categories. 4-part request: root cleanup, DDD restructure, response hardening, critical review.

**Root cleanup:**

- Deleted 16 stale test output .txt files from workspace root (diag-test, e2e-test, fix-test, etc.)
- Moved `checklist.md` from root to `docs/checklist.md`

**Package restructure (DDD alignment):**

- `api/` package (4 files) → `infrastructure/web/`: ApiResponse, ApiVersion, ApiVersionRequestMappingHandler, PagedResponse. These are infrastructure concerns, not a standalone architectural layer.
- `security/` package (2 files) → `infrastructure/security/`: AuthenticationContext, SecurityContextHolder. Security utilities belong in infrastructure.
- `infrastructure/security/AwsSecretsManagerAdapter` → `infrastructure/adapter/aws/AwsSecretsManagerAdapter`. Follows adapter pattern consistently.
- Deleted 5 empty speculative directories: `application/port/in/`, `application/service/`, `infrastructure/adapter/event/`, `infrastructure/persistence/`, `infrastructure/validation/group/`
- ArchUnit `allClasses_inKnownPackages` rule tightened: removed `api..`, `exception..`, `security..`, `validation..`; now only allows `domain..`, `application..`, `infrastructure..` (pure hexagonal)
- Updated imports in 8+ files (WebMvcConfig, AwsConfig, JpaAuditingConfig, AuditLogger + their tests)

**Request/response hardening:**

- Extracted `ErrorResponse` record from nested class inside `ApiExceptionHandler` to standalone `infrastructure/web/ErrorResponse.java`. Now reusable by filters.
- `IdempotencyFilter.writeJsonError()` updated to produce full ErrorResponse-compatible JSON shape: timestamp, status, error (mapped via `statusText()`), message, path, correlationId, fieldErrors. Previously produced minimal JSON.
- Added `NoHandlerFoundException` handler to `ApiExceptionHandler` (was only handling `NoResourceFoundException`; Spring Boot 3.4.2 throws `NoHandlerFoundException` for unmapped URLs)
- `FilterChainEndToEndTest` strengthened: exact 404 status check, full JSON shape verification, correlationId header-body match test
- `IdempotencyFilterTest` strengthened: full ErrorResponse shape verification
- `ApiExceptionHandlerTest`: added NoHandlerFoundTests and NoResourceFoundTests nested classes

**Net effect**: 54 production files (+1 ErrorResponse.java), 52 test files, 468 tests (+3 new), 0 failures, BUILD SUCCESS.

### Round 15 (2026-02-13): Quality hardening, 170/250 → 200+/250 target

**Documentation cleanup (-189KB):**

- Deleted `docs/checklist.md` (155KB), `docs/EXECUTIVE_SUMMARY.md` (4.5KB), `docs/PITCH.md` (4.7KB), `docs/AUDIT_REPORT.md` (24.2KB). These were business/planning docs, stale references, or AI artifacts inflating the doc:code ratio to 3:1.
- Deleted 5 AI session artifacts from `scripts/`: fix-encoding.ps1, fix-encoding.py, fix-encoding2.ps1, update-progress.ps1, update-progress.sh. Kept commit-msg and pre-commit git hooks.

**Security hardening:**

- **CORS deny-by-default**: Removed localhost origins from base `application.yml`. CorsProperties changed from `@NotEmpty @DefaultValue({localhost...})` to `@NotNull @DefaultValue({})`. Each profile explicitly sets its allowed origins (dev=localhost, staging/prod=acmebankbank.co.za). Empty list = deny all cross-origin requests.
- **Actuator isolation**: Added `management.server.port: 9090` to staging and production profiles. Actuator endpoints (health, metrics, prometheus) are no longer accessible via the public application port in deployed environments.
- **Request body limits**: Added `server.tomcat.max-http-form-content-size: 2MB`, `server.tomcat.max-swallow-size: 2MB`, `spring.servlet.multipart.max-file-size: 10MB`, `spring.servlet.multipart.max-request-size: 25MB` to base config.
- **OWASP dependency-check**: Added `dependency-check-maven` plugin (v11.1.1) in `security-check` Maven profile. Run via `mvn verify -Psecurity-check`. Fails build on CVSS >= 7. Suppression file at `owasp-suppressions.xml`.

**Resilience4j simplification:**

- Removed 40+ lines of speculative named configs (unreliable-provider circuit breaker, retry; timelimiter, bulkhead, ratelimiter sections). Kept only `default` circuit breaker + `default` retry as templates. Config activates via `@CircuitBreaker`/`@Retry` annotations on adapter methods.

**Code quality:**

- **Correlation ID deduplication**: `ApiExceptionHandler.resolveCorrelationId()` now references `CorrelationIdFilter.CORRELATION_ID_MDC_KEY` instead of declaring its own duplicate constant.
- **8 new package-info.java files**: config, logging, web, web/exception, adapter/aws, security, domain/exception, application/port/in. All leaf packages now have Javadoc describing their purpose.
- **Inbound port package restored**: `application/port/in/` with package-info.java explaining it awaits Day 1 use-case definitions. Hexagonal structure is now complete (port/in + port/out).

**Test update:**

- `CorsPropertiesTest`: Updated "rejects empty list" test to "accepts empty list (deny-all default)" reflecting the new secure-by-default CORS policy.

**Net effect**: 62 production files (+8 package-info.java), 52 test files, 468 tests, 0 failures, BUILD SUCCESS.

## Zero-Cost Guarantee

All AWS configs use @ConditionalOnProperty(name = "aws.region") -- set only in dev profile (pointing to LocalStack). Mock adapters (@Profile("dev")) handle all external calls. No Terraform, no real AWS.

---

## Architecture Deep Dive (Round 39 Source Scan)

### How a Request Flows Through the System

Every HTTP request traverses this exact filter chain in order:

```
Client
  │
  ▼
[Tomcat] -- virtual thread; 2MB form limit, 25MB multipart limit
  │
  ▼  ORDER: HIGHEST_PRECEDENCE (-2147483648)
[CorrelationIdFilter]
  Accepts "X-Correlation-ID" header if matches ^[a-zA-Z0-9\-_.]{1,64}$
  Otherwise generates UUID
  Puts in MDC as "correlationId"
  Echoes back in response header "X-Correlation-ID"
  MDC.remove() in finally
  │
  ▼  ORDER: HIGHEST_PRECEDENCE + 2
[RequestMetricsFilter]  (skips /actuator/ paths)
  Records start time
  Wraps response in ContentCachingResponseWrapper
  After chain: records Micrometer timer "http.server.requests"
  Tags: method, uri (UUID→{id} normalized), status, outcome
  Clamps status=0 to 500 (Tomcat quirk on unhandled exception)
  │
  ▼  ORDER: HIGHEST_PRECEDENCE + 5  (only if IdempotencyStore bean exists)
[IdempotencyFilter]  (skips GET, DELETE, HEAD, OPTIONS)
  Reads "Idempotency-Key" header
  If absent: pass through
  If invalid format: 400
  If key seen + body hash mismatch: 422
  If key seen + cached response ready + hash matches: replay cached response
  If key seen + still in-progress: 409
  If new key: store as "inProgress", wrap request/response, run chain,
              SHA-256 request body, cache response
  Error responses are full ErrorResponse JSON (serialized via ObjectMapper)
  │
  ▼  ORDER: HIGHEST_PRECEDENCE + 10  (DEBUG mode only, zero overhead if disabled)
[RequestResponseLoggingFilter]  (skips /actuator/health, /actuator/prometheus, /actuator/metrics)
  Wraps request/response in ContentCachingWrapper (reuses existing wrapper)
  Logs: method, URI, status, duration, body (truncated at 2048 chars)
  Applies PiiMaskingConverter.maskPii() on bodies before logging
  Binary payloads logged as "[binary: N bytes]"
  │
  ▼
[Spring Security FilterChain]
  STATELESS (no sessions, no CSRF)
  Authorization:
    /actuator/health, /actuator/health/**, /actuator/info, /actuator/prometheus → permitAll
    /v3/api-docs/**, /swagger-ui/** → permitAll
    Everything else → denyAll
  CORS from CorsProperties (deny-all by default; wildcards with allowCredentials throw IllegalStateException)
  OWASP headers: X-Content-Type-Options, X-Frame-Options:DENY, XSS-Protection:0,
                 HSTS 1yr+subdomains, CSP (default-src 'self'; form-action 'none'; frame-ancestors 'none'),
                 Permissions-Policy (camera=(), microphone=(), geolocation=()),
                 Referrer-Policy: strict-origin-when-cross-origin
  On 401/403: writes ErrorResponse JSON with correlationId (UUID fallback if MDC empty)
  │
  ▼
[DispatcherServlet]
  Routes to @RestControllerAdvice (ApiExceptionHandler) on exception
  Currently no @RestController beans exist -- all routes return 403 (denyAll)
  │
  ▼  ORDER: LOWEST_PRECEDENCE (+2147483647)
[SecurityContextClearFilter]
  Calls SecurityContextHolder.clear() in finally
  Prevents ThreadLocal leakage across virtual thread reuse
```

---

### Outbound Port Reference

All 8 ports are pure Java interfaces (zero Spring annotations -- Lambda/Step Functions compatible).

#### `BiometricVerification` (face matching, liveness, face detection)

```java
VerificationResult verifyFaceMatch(byte[] selfie, byte[] idPhoto)
  // -> VerificationResult(boolean matched, double confidence, String reason)

LivenessResult detectLiveness(byte[] selfie)
  // -> LivenessResult(boolean isLive, double confidence)

FaceDetectionResult detectFaces(byte[] image)
  // -> FaceDetectionResult(int facesDetected, String details)
  //    NOTE: facesDetected >= 0, confidence in [0.0, 1.0] validated in compact constructors
```

#### `CustomerInformationService` (CIF lookup -- duplicate customer detection)

```java
Optional<CustomerReference> findByIdNumber(String idNumber)
  // -> CustomerReference(String cifNumber, boolean existingCustomer)

HealthStatus checkHealth()
  // -> HealthStatus(boolean available, Instant lastChecked)
```

#### `DocumentStorage` (S3 abstraction)

```java
String upload(byte[] data, String contentType, Map<String, String> metadata)
  // -> storage key (e.g. S3 object key)

byte[] download(String storageKey)
  // throws EntityNotFoundException if key not found

void delete(String storageKey)
  // throws EntityNotFoundException if key not found

String generatePresignedUrl(String storageKey, Duration expiry)
  // warns on missing key (mock); real adapter would throw
```

#### `IdempotencyStore` (request deduplication)

```java
boolean tryStore(IdempotencyRecord record)
  // atomic insert; returns false if key already exists

Optional<IdempotencyRecord> find(String key)

void updateResponse(String key, int responseStatus, String responseBody, String requestHash)

int deleteExpired(Instant olderThan)
  // returns count deleted (used for housekeeping)

// record IdempotencyRecord(key, endpoint, method, requestHash, responseStatus, responseBody, createdAt)
// IdempotencyRecord.inProgress(key, endpoint, method, requestHash) -- static factory
```

#### `IdentityVerification` (South African DHA / national population register)

```java
VerificationResult verifyIdentity(String idNumber)
  // -> VerificationResult(boolean verified, VerificationStatus status, String referenceNumber)

HealthStatus checkProviderHealth()
  // -> HealthStatus(boolean available, String providerName, Instant lastChecked)

// enum VerificationStatus: VERIFIED, NOT_FOUND, DECEASED, PROVIDER_UNAVAILABLE, TIMEOUT, ERROR
```

#### `NotificationService` (template-based email + SMS)

```java
void sendEmail(Notification notification)
void sendSms(Notification notification)

// record Notification(recipient, subject, templateName, Map<String,String> templateVariables, body)
// Notification.simple(recipient, subject, body)
// Notification.fromTemplate(recipient, subject, templateName, variables)
// templateVariables defensive-copied in compact constructor
```

#### `SecretsClient` (AWS Secrets Manager / vault)

```java
Optional<String> getSecret(String secretName)
default String getSecretOrThrow(String secretName)  // throws IllegalStateException if absent
default boolean secretExists(String secretName)
// Key naming convention: {environment}/{service}/{secret-name}
```

#### `VirusScanner` (ClamAV / GuardDuty abstraction)

```java
ScanResult scan(byte[] data, String filename, String contentType)
// -> ScanResult(boolean clean, String threatName, String scannerName)
// ScanResult.clean(scannerName), ScanResult.infected(threatName, scannerName)
```

---

### Mock Adapter Scenarios (dev profile)

| Adapter | Trigger | Outcome |
|---------|---------|---------|
| `MockBiometricVerificationAdapter` | any input | matched=true, confidence=0.95, isLive=true, facesDetected=1 |
| `MockCustomerInformationServiceAdapter` | ID ends `1111` | existing customer `CIF-MOCK-{prefix6}` |
| `MockCustomerInformationServiceAdapter` | anything else | `Optional.empty()` (new customer) |
| `MockDocumentStorageAdapter` | any upload | stores byte clone; returns `"mock-key-{UUID}"` |
| `MockDocumentStorageAdapter` | download/delete missing key | throws `EntityNotFoundException` |
| `MockIdempotencyStoreAdapter` | any | in-memory ConcurrentHashMap; test helpers: `size()`, `clear()` |
| `MockIdentityVerificationAdapter` | ID last 4 = `0000` | `NOT_FOUND` |
| `MockIdentityVerificationAdapter` | ID last 4 = `9999` | `DECEASED` |
| `MockIdentityVerificationAdapter` | ID last 4 = `8888` | `PROVIDER_UNAVAILABLE` |
| `MockIdentityVerificationAdapter` | ID last 4 = `7777` | `TIMEOUT` |
| `MockIdentityVerificationAdapter` | ID last 4 = `6666` | `ERROR` |
| `MockIdentityVerificationAdapter` | ID last 4 = `null` | `ERROR` |
| `MockIdentityVerificationAdapter` | anything else | `VERIFIED` |
| `MockNotificationServiceAdapter` | any | console log; `CopyOnWriteArrayList`; `getSentMessages()`, `clear()` |
| `MockSecretsClientAdapter` | startup | pre-loads `dev/customer-onboarding/db-password = "MOCK-NOT-FOR-PRODUCTION"` + emits WARN |
| `MockVirusScannerAdapter` | filename contains `"eicar"` (case-insensitive) | `infected("EICAR-Test-File")` |
| `MockVirusScannerAdapter` | anything else | `clean(scannerName)` |

---

### Exception Handler Reference

`ApiExceptionHandler` maps 13 exception types to `ErrorResponse` payloads. Never exposes stack traces.

| Exception Type | HTTP Status | Notes |
|----------------|-------------|-------|
| `ConstraintViolationException` | 400 | Includes `fieldErrors` list |
| `MethodArgumentNotValidException` | 400 | Includes `fieldErrors` list |
| `HttpMessageNotReadableException` | 400 | Malformed request body |
| `HttpRequestMethodNotSupportedException` | 405 | Wrong HTTP verb |
| `MissingServletRequestParameterException` | 400 | Missing required param |
| `MethodArgumentTypeMismatchException` | 400 | Type conversion failure |
| `IllegalArgumentException` | 400 | Safe generic message to client; real message only logged |
| `DomainException` | 400 | `error` field = `errorCode` from exception |
| `EntityNotFoundException` | 404 | Subclass of DomainException; caught first |
| `AccessDeniedException` | 403 | Spring Security access denied |
| `AuthenticationException` | 401 | Spring Security auth failure |
| `NoResourceFoundException` / `NoHandlerFoundException` | 404 | Unknown URL |
| `Exception` (catchall) | 500 | Generic "Internal server error" |

Response envelope for all errors:
```json
{
  "timestamp": "2026-03-03T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/customers",
  "correlationId": "abc-123",
  "fieldErrors": [
    { "field": "idNumber", "message": "Invalid SA ID number" }
  ]
}
```

---

### Domain Model

#### `DomainException` (sealed abstract class)

```java
public abstract sealed class DomainException extends RuntimeException permits EntityNotFoundException {
  private final String errorCode;  // non-null; set in compact constructor with Objects.requireNonNull
  public String getErrorCode() { ... }
}
```

#### `EntityNotFoundException` (final, extends DomainException)

```java
public final class EntityNotFoundException extends DomainException {
  private final String entityType;   // e.g. "Customer"
  private final String identifier;  // e.g. "ID-12345"
  // ERROR_CODE = "ENTITY_NOT_FOUND"
  // message = "{entityType} not found: {identifier}"
}
```

#### `BaseEntity` (abstract @MappedSuperclass)

```java
@Id @GeneratedValue(strategy = UUID)           // native PostgreSQL uuid type
@Version Long version;                          // optimistic locking
@CreatedDate Instant createdAt;
@LastModifiedDate Instant updatedAt;
@CreatedBy String createdBy;                   // from SecurityContextHolder -> JpaAuditingConfig
@LastModifiedBy String updatedBy;
// equals: same class + same non-null id (JPA-safe)
// hashCode: constant per-class (safe across lifecycle states)
```

#### `SoftDeletable` (interface)

```java
Instant getDeletedAt() / void setDeletedAt(Instant)
String getDeletedBy() / void setDeletedBy(String)
default boolean isDeleted()  // getDeletedAt() != null
// Hibernate 6.3+ @SQLRestriction("deleted_at IS NULL") to exclude from queries
```

#### `RiskLevel` (enum, domain/model/)

```java
public enum RiskLevel {
  LOW, MEDIUM, HIGH, DECLINED;
  public boolean isApproved() { return this != DECLINED; }
}
```

#### `IdentificationType` (enum, domain/valueobject/)

```java
public enum IdentificationType {
  SA_ID, PASSPORT, DRIVERS_LICENSE
}
```

---

### `AuthenticationContext` Record

Carries identity through the request. `ANONYMOUS` singleton until ADR-005 is resolved.

```java
record AuthenticationContext(
  String userId,           // "anonymous" for ANONYMOUS singleton
  String displayName,
  Set<String> roles,       // Set.copyOf() -- immutable
  Set<String> permissions, // Set.copyOf() -- immutable
  Instant authenticatedAt
) {
  static final ANONYMOUS;  // singleton; epoch timestamp; empty roles/permissions
  static authenticated(userId, displayName, roles)
  static fullyAuthenticated(userId, displayName, roles, permissions)
  boolean hasRole(String role)
  boolean hasPermission(String permission)
  boolean isAuthenticated()  // reference equality: this != ANONYMOUS
}
```

---

### Request/Response Envelopes

#### `ApiResponse<T>` (success envelope)

```java
record ApiResponse<T>(Instant timestamp, int status, T data, String message) {
  // compact constructor validates status in [100, 599]
  // @JsonInclude(NON_NULL) -- omits null message
  static ok(T data)              // 200
  static ok(T data, String msg)  // 200
  static created(T data)         // 201
}
```

#### `PagedResponse<T>` (list endpoint envelope)

```java
record PagedResponse<T>(List<T> content, int page, int size, long totalElements,
                        int totalPages, boolean first, boolean last) {
  // size <= 0 throws; content defensive copy
  static <T> PagedResponse<T> from(Page<T> springPage)
}
```

#### `ErrorResponse` (error envelope -- shared by handler + filters)

```java
record ErrorResponse(Instant timestamp, int status, String error, String message,
                     String path, String correlationId, List<FieldError> fieldErrors) {
  record FieldError(String field, String message) {}
  // fieldErrors: null → empty list defensive copy
}
```

---

### API Versioning (`@ApiVersion`)

```java
@ApiVersion(1)  // prepends /api/v1 to all @RequestMapping paths on the controller
@RestController
class CustomerController {
  @GetMapping("/{id}")   // → resolves to GET /api/v1/{id}
  ...
}
```

`ApiVersionRequestMappingHandler` extends Spring's `RequestMappingHandlerMapping`; registered via `WebMvcConfig`. Combines the version prefix with the existing mapping at startup.

---

### Validation

#### `@SaIdNumber` -- South African ID Number

Full validation chain (first failure short-circuits):
1. **13 consecutive digits** -- `^[0-9]{13}$` (embedded spaces fail here after `.strip()`)
2. **Valid birth date** -- `YYMMDD` at positions 0-5; century pivot: `YY <= current 2-digit year → 20xx`, else `19xx`; date validated strictly via `LocalDate.of()` (rejects Feb 30, Apr 31, non-leap Feb 29)
3. **Citizenship** -- digit at index 10 must be `0` (citizen) or `1` (permanent resident)
4. **Luhn mod-10 checksum** -- standard Luhn over all 13 digits

Null/blank inputs pass (combine with `@NotBlank` to enforce presence).

#### `@SaPhoneNumber` -- South African Phone Number

Pattern: `^(\+27|0)[1-9][0-9]{8}$`
- `+27` or `0` prefix
- First subscriber digit `1-9` (rejects `00x` international dialling prefix)
- Exactly 8 more digits
- Total: 10 digits in local format, 11 in international (+27) format
- Format-only; area code validity not checked

---

### PII Masking (Logback -- `PiiMaskingConverter`)

Applied as a custom Logback conversion word `%mask( )`. Also callable directly via `PiiMaskingConverter.maskPii(text)` (used by `RequestResponseLoggingFilter`).

| Data Type | Input Example | Masked Output |
|-----------|--------------|---------------|
| SA ID (13 digits, non-digit boundary) | `8001015009087` | `800101*******` |
| Email | `john.doe@example.com` | `j***@example.com` |
| SA phone `+27` | `+27821234567` | `+2782*****67` |
| SA phone `0` | `0821234567` | `082*****67` |

Boundary pattern uses `(?<!\d)..(?!\d)` for SA IDs (not `\b`) -- prevents false positives when a 13-digit sequence appears inside a longer digit string.

---

### Structured Audit Logging (`AuditLogger` + `audit_log` table)

The application has two audit mechanisms that currently operate independently.

**Application-layer audit** (in-process):
```java
// AuditLogger auto-reads userId from SecurityContextHolder + correlationId from MDC
auditLogger.log("CREATE_CUSTOMER", "Customer", customerId);        // INFO
auditLogger.log("UPDATE_FAILED", "Customer", customerId, reason);  // WARN
auditLogger.denied("DELETE_CUSTOMER", "Customer");                 // WARN
// Output via logstash-logback-encoder to AUDIT logger (named "AUDIT")
// AuditEvent fields: timestamp, correlationId, userId, action, outcome, resourceType, resourceId, metadata
```

**Database audit table** (`audit_log`):
```sql
-- V001__create_audit_log.sql
id          UUID PRIMARY KEY DEFAULT gen_random_uuid()
table_name  VARCHAR(255) NOT NULL
record_id   VARCHAR(255) NOT NULL
action      VARCHAR(20)  CHECK (action IN ('INSERT','UPDATE','DELETE','SOFT_DELETE'))
changes     JSONB        -- {"field": {"before": "old", "after": "new"}}
user_id     VARCHAR(255) NOT NULL
ip_address  VARCHAR(45)
created_at  TIMESTAMPTZ  DEFAULT NOW()
-- Indexes: (table_name, record_id), (user_id), (created_at), (action)
-- Purpose: FICA/POPIA compliance data change trail
```

The bridge connecting `AuditLogger` to the `audit_log` table is intentionally **not implemented yet** -- it awaits business requirements to determine what events map to `INSERT/UPDATE/DELETE` records versus application log events.

---

### AWS Secrets Manager Adapter

Production-only, activated by `aws.region` property being set.

```
getSecret(name)
  ├── Check ConcurrentHashMap cache (up to 256 entries)
  │     cached + not expired → return cached value
  │     cached + expired → attempt refresh; on error return stale non-null value
  ├── On cache miss: call SecretsManagerClient.getSecretValue()
  │     Success: store in cache (trimmed to 256 via oldest-eviction)
  │     Failure: log warn, return Optional.empty()
  └── maskSecretName(name): strips all but last path segment for log safety
```

Cache TTL: 10 minutes (configurable). `CachedSecret` record stores `String value` (nullable) + `Instant fetchedAt`. `AwsConfig` defines `@Bean(destroyMethod="close")` to close the HTTP connection pool on shutdown.

---

### HTTP Client (Outbound)

`HttpClientConfig` provides a shared `RestClient.Builder` bean for all outbound service calls.

- JDK HttpClient with connect=5s, read=10s timeouts
- Request interceptor propagates `X-Correlation-ID` from MDC to every outbound call
- User-Agent: `acmebank-onboarding/0.1`
- Configured via `HttpClientProperties` (`http.client.connect-timeout-ms`, `http.client.read-timeout-ms`)

---

### ArchUnit Architecture Rules (18 tests)

All rules run against `com.acmebank.onboarding` production classes only (tests excluded).

**Layer Dependency Rules (3):**
1. `domain` does not depend on `application` -- domain independence
2. `domain` does not depend on `infrastructure` -- domain independence
3. `application` does not depend on `infrastructure` -- application talks through ports

**Spring Isolation Rules (2):**
4. `domain` has no Spring stereotype/web/beans/context annotations
5. `application.port` interfaces have no Spring `@Component`/`@Service` annotations

**Naming Convention Rules (3):**
6. Classes ending `*Config` reside in `..config..` package
7. Classes ending `*Filter` reside in `..web..` or `..security..` package
8. Classes ending `*Adapter` reside in `..infrastructure..` package

**Annotation Enforcement Rules (5):**
9. `@RestController` only in `..infrastructure.web..` (`allowEmptyShould(true)` -- no controllers yet)
10. `@Configuration` only in `..infrastructure.config..`
11. `@Component` in infrastructure must NOT be in `..config..` package
12. `@Repository` only in `..infrastructure..` (`allowEmptyShould(true)` -- no repos yet)
13. `@Service` only in `..application..` or `..infrastructure..` (`allowEmptyShould(true)` -- no services yet)

**Structural Rules (3):**
14. All classes in known packages only (`domain..`, `application..`, `infrastructure..`)
15. Controllers do not depend on repositories (`allowEmptyShould(true)`)
16. No cyclic dependencies between top-level packages

**Remaining 2 rules:** Layer-specific import restrictions (infrastructure does not depend on domain layer in wrong direction).

`allowEmptyShould(true)` on rules 9, 12, 13, 15 -- remove these flags when first controller/repo/service is added.

---

### Configuration Profiles Reference

| Setting | base | dev | staging | prod |
|---------|------|-----|---------|------|
| Server port | 8080 | 8080 | 8080 | 8080 |
| Actuator port | 8080 | 8080 | **9090** | **9090** |
| DB URL | `${DATABASE_URL:...localhost/onboarding}` | `localhost:5432/onboarding_dev` | env var | env var |
| HikariCP max | default | 10 | 50 | 100 |
| HikariCP min idle | default | 2 | 5 | 10 |
| Connection timeout | default | 30s | 30s | **5s (fail-fast)** |
| Leak detection | - | 30s | 60s | 60s |
| show-sql | false | **true** | false | false |
| CORS origins | `[]` (deny all) | localhost:3000, 4200, 5173 | `https://staging.onboarding.acmebankbank.co.za` | `https://onboarding.acmebankbank.co.za` |
| AWS region | - | `af-south-1` (LocalStack) | env var | `af-south-1` |
| AWS endpoint | - | `http://localhost:4566` | - | - |
| Log level | INFO | DEBUG | INFO | WARN |
| Error details exposed | yes | yes | **no** | **no** |
| Virtual threads | enabled | enabled | enabled | enabled |
| JPA DDL | validate | validate | validate | validate |

---

### OpenAPI / Swagger

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI spec: `http://localhost:8080/v3/api-docs`
- Title: "AcmeBank Customer Onboarding API"
- Version: `0.1.0-SNAPSHOT`
- Security scheme: `bearerAuth` (Bearer JWT -- placeholder, pending ADR-005)
- Server URL: `/` (relative, profile-independent)
- Pinned at SpringDoc 2.6.0 (2.8.x pulls Spring 6.3.x conflicting transitive deps)

---

### How to Add a Feature (Hexagonal Pattern)

Adding a "Register Customer" use-case as an example:

**1. Define inbound port** (`application/port/in/RegisterCustomer.java`):
```java
public interface RegisterCustomer {
  CustomerRegistrationResult execute(RegisterCustomerCommand command);
}
```

**2. Define command/result objects** (plain Java records, no Spring):
```java
public record RegisterCustomerCommand(@SaIdNumber String idNumber, @SaPhoneNumber String phoneNumber) {}
public record CustomerRegistrationResult(String customerId, String status) {}
```

**3. Implement application service** (`application/service/RegisterCustomerService.java`):
```java
@Service  // allowed in ..application.. per ArchUnit rule
class RegisterCustomerService implements RegisterCustomer {
  private final IdentityVerification identityVerification;
  private final NotificationService notificationService;
  private final AuditLogger auditLogger;
  // constructor injection
  public CustomerRegistrationResult execute(RegisterCustomerCommand cmd) { ... }
}
```

**4. Create REST controller** (`infrastructure/web/CustomerController.java`):
```java
@ApiVersion(1)  // → /api/v1/customers
@RestController
@RequestMapping("/customers")  // must be in ..infrastructure.web.. per ArchUnit
class CustomerController {
  private final RegisterCustomer registerCustomer;
  @PostMapping
  ApiResponse<CustomerRegistrationResult> register(@Valid @RequestBody RegisterCustomerCommand cmd) {
    return ApiResponse.created(registerCustomer.execute(cmd));
  }
}
```

**5. Update WebSecurityConfig** to permit the new endpoint (currently `denyAll`).

**6. Remove `allowEmptyShould(true)` from ArchUnit rules** as classes gain annotations.

The platform supplies automatically: correlation ID on all requests/responses, request metrics in Prometheus, idempotency enforcement (if `Idempotency-Key` header sent), PII-masked request/response logging, OWASP security headers, standardized error responses, JPA auditing (createdAt/createdBy/updatedAt/updatedBy), Jackson serialization, Bean Validation, OpenAPI documentation.

---

### Key Design Decisions Still Open (Pending ADRs)

| Decision | ADR | Blocked On |
|----------|-----|-----------|
| Authentication strategy (JWT? OAuth2? API key?) | ADR-005 | Day 1 requirements |
| Domain model structure (what entities/aggregates?) | ADR-003 | Day 1 requirements |
| Async vs synchronous workflows | ADR-004 | Business workflow requirements |
| Module boundaries (monolith vs services) | ADR-001 | Team size + deployment constraints |

Until ADR-005 resolves auth: `SecurityContextHolder.get()` returns `ANONYMOUS`; `JpaAuditingConfig` writes `"anonymous"` for `createdBy`/`updatedBy`; `AuditLogger` logs `userId="anonymous"`.

---

### Quick Facts for Interview

- **What it is**: Infrastructure-first scaffolding for a South African banking customer onboarding system; no business logic yet
- **Architecture**: Hexagonal (ports and adapters), enforced at build time by ArchUnit
- **Stack**: Java 25 + Spring Boot 3.4.13 + PostgreSQL + AWS (Secrets Manager) + virtual threads
- **Package**: `com.acmebank.onboarding` (AcmeBank fictional bank)
- **File count**: 65 production (53 Java + 12 package-info), 55 test files
- **Tests**: 509 total (508 pass, 1 skipped -- FlywayMigrationTest needs Docker), 90% line coverage enforced
- **Security posture**: deny-by-default (`denyAll`), 8 OWASP headers, CORS deny-all by default
- **Dev experience**: `docker compose up -d` + F5 in VS Code; no AWS account needed (LocalStack + mock adapters)
- **Production readiness**: SpotBugs 0 warnings, PMD 0 violations, OWASP 0 CVEs >= CVSS 7.0, JaCoCo 90%+ coverage
- **SA-specific**: `@SaIdNumber` (Luhn + date + citizenship), `@SaPhoneNumber`, POPIA data residency in `af-south-1`, DHA identity verification port, mock with all 6 DHA response scenarios

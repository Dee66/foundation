# Quick Reference

**Print this. Pin it to your monitor.**

---

## Build Commands

| Command | What it does |
| ------- | ----------- |
| `mvn clean verify -Dspotless.check.skip=true` | Full build + 493 tests + coverage + static analysis |
| `mvn test` | Tests only |
| `mvn verify -Psecurity-check` | Full build + OWASP dependency scan |
| `docker compose up -d` | Start PostgreSQL + LocalStack |
| `docker compose down -v` | Stop and delete data volumes |
| `mvn spring-boot:run -Dspring-boot.run.profiles=dev` | Run the app |

Do **not** run `mvn spotless:apply` (known import duplication bug). Fix formatting manually.

---

## Package Map

```text
application/port/in/    -> Inbound ports (use case interfaces)
application/port/out/   -> Outbound ports (8 service interfaces)
domain/exception/       -> DomainException (sealed), EntityNotFoundException
domain/model/           -> BaseEntity, SoftDeletable, your entities
infrastructure/adapter/ -> Mock + AWS adapters
infrastructure/config/  -> Spring @ConfigurationProperties
infrastructure/web/     -> Filters, controllers, response types
```

**Rule**: domain imports nothing. Application imports domain only. Infrastructure imports both.

---

## Creating Things

| I want to... | Create | Where |
| ----------- | ------ | ----- |
| Add a use case | Interface | `application/port/in/` |
| Add business logic | `@Service` class implementing the port | `application/service/` |
| Add an endpoint | `@RestController` + `@ApiVersion(1)` | `infrastructure/web/` |
| Add a domain exception | Class extending `DomainException` | `domain/exception/` (update `permits` clause) |
| Add config properties | `@ConfigurationProperties` record with `@Validated` | `infrastructure/config/` |
| Add a DB migration | SQL file | `src/main/resources/db/migration/V###__description.sql` |

---

## Response Types

```java
ApiResponse.ok(data)                  // 200 with data
ApiResponse.created(data)             // 201 with data
ApiResponse.noContent()               // 200, null data
throw new EntityNotFoundException("Customer", customerId)   // 404
throw new DomainException("INVALID_STATE", "message")       // 400
```

---

## Test Conventions

- Name: `methodName_scenario_expectedBehavior()`
- Assert: `assertThat(x)` (AssertJ), never `assertEquals`
- Group: `@Nested` + `@DisplayName`
- Coverage: 90% minimum (JaCoCo enforced)

---

## Key URLs (dev)

| URL | Purpose |
| --- | ------- |
| `localhost:8080/actuator/health` | Health check |
| `localhost:8080/swagger-ui.html` | OpenAPI docs |
| `localhost:8080/actuator/prometheus` | Metrics |
| `localhost:5432` | PostgreSQL (user: onboarding) |
| `localhost:4566` | LocalStack (AWS mocks) |

---

## Profiles

| Profile | Database | AWS | Logging |
| ------- | -------- | --- | ------- |
| dev | Docker PostgreSQL | LocalStack (localhost:4566) | DEBUG |
| staging | RDS | Real (af-south-1) | INFO |
| prod | RDS Multi-AZ | Real (af-south-1) | WARN |
| test | H2 (PostgreSQL mode) | Mock adapters | DEBUG |

---

## The 8 Outbound Ports

| Port | Dev adapter | What it does |
| ---- | ---------- | ----------- |
| IdentityVerification | Mock (6 outcomes by ID suffix) | DHA identity check |
| BiometricVerification | Mock (always match) | Face liveness |
| DocumentStorage | Mock (ConcurrentHashMap) | S3 file storage |
| CustomerInformationService | Mock (ID ending "1111" = existing) | CIF lookup |
| NotificationService | Mock (logs to console) | SMS/email |
| VirusScanner | Mock (always clean) | File scanning |
| IdempotencyStore | Mock (ConcurrentHashMap) | Request dedup |
| SecretsClient | Mock + AwsSecretsManagerAdapter | Credential retrieval |

---

## Filter Chain (automatic, no config needed)

```text
Request -> Security headers -> Correlation ID -> Idempotency -> Metrics -> Logging -> Your code
```

---

## Open Decisions (need stakeholder input)

| ADR | Topic | Read it |
| --- | ----- | ---- |
| 001 | Single vs multi-module Maven | `docs/adr/ADR_001_MODULE_STRUCTURE.md` |
| 003 | Anemic vs rich domain model | `docs/adr/ADR_003_DOMAIN_MODEL_APPROACH.md` |
| 004 | REST-only vs event-driven | `docs/adr/ADR_004_SYNCHRONOUS_VS_ASYNCHRONOUS.md` |
| 005 | Authentication strategy | `docs/adr/ADR_005_AUTHENTICATION_STRATEGY.md` |

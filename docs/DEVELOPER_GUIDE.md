# Developer Onboarding Guide

**Audience**: Developers joining the team  
**Last updated**: 2026-02-12

---

## Quick Start

### Prerequisites

| Tool | Version | Check |
|------|---------|-------|
| Java | 21+ (Temurin recommended) | `java -version` |
| Maven | 3.8+ | `mvn -version` |
| Docker | Latest | `docker --version` (for PostgreSQL, LocalStack) |
| Git | Latest | `git --version` |

### Build & Test

```bash
cd customer-onboarding
mvn clean verify          # Full build: compile + test + coverage + static analysis
mvn clean test            # Tests only (faster)
mvn spotless:apply        # Auto-fix formatting violations
```

**Expected output**: 408 tests, 0 failures, BUILD SUCCESS.

### Run Locally

```bash
# Start PostgreSQL + LocalStack
docker-compose up -d

# Run the application
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

The app starts on `http://localhost:8080`:
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health check: `http://localhost:8080/actuator/health`
- Metrics: `http://localhost:8080/actuator/metrics`

---

## Project Structure

```
customer-onboarding/
├── pom.xml                           # Maven config, all dependencies
├── spotbugs-exclude.xml              # SpotBugs suppressions
├── src/
│   ├── main/
│   │   ├── java/com/acmebank/onboarding/
│   │   │   ├── api/                  # API versioning, response DTOs
│   │   │   ├── application/          # Use cases, ports (in/out)
│   │   │   ├── domain/              # Entities, exceptions, events
│   │   │   ├── infrastructure/      # Spring config, adapters, web
│   │   │   └── security/            # Auth context abstractions
│   │   └── resources/
│   │       ├── application.yml       # Base config
│   │       ├── application-dev.yml   # Dev profile overrides
│   │       ├── application-staging.yml
│   │       ├── application-prod.yml
│   │       └── db/migration/         # Flyway SQL migrations
│   └── test/
│       ├── java/com/acmebank/onboarding/
│       │   ├── architecture/         # ArchUnit rules (18 tests)
│       │   ├── domain/               # Domain model tests
│       │   ├── infrastructure/       # Adapter, config, web tests
│       │   └── validation/           # Custom validator tests
│       └── resources/
│           └── application.yml       # Test config (H2 in-memory)
└── docs/
    ├── adr/                          # Architecture Decision Records
    ├── ARCHITECTURE.md               # Technical architecture overview
    ├── EXECUTIVE_SUMMARY.md          # Management summary
    └── mental_model.md               # AI agent context file
```

---

## Architecture Rules (Must Know)

The build **enforces** hexagonal architecture via ArchUnit. These will break your build if violated:

### 1. Layer Dependencies

```
Domain  ←——  Application  ←——  Infrastructure
  ↑              ↑
  │              │
  └──────────────┘
       (allowed)
```

- **Domain** (`domain/`) → can import nothing outside domain
- **Application** (`application/`) → can import domain only
- **Infrastructure** (`infrastructure/`) → can import application + domain

**Common violation**: importing a Spring annotation in a domain class.

```java
// ❌ WRONG — Spring annotation in domain
package com.acmebank.onboarding.domain.model;
import org.springframework.stereotype.Component;  // Will fail ArchUnit

// ✅ RIGHT — pure Java in domain
package com.acmebank.onboarding.domain.model;
import jakarta.persistence.Entity;  // JPA is allowed (persistence annotations)
```

### 2. Port Purity

Application ports (`application/port/in/` and `application/port/out/`) must be pure Java interfaces — no Spring annotations.

```java
// ❌ WRONG
@Repository
public interface CustomerRepository { ... }

// ✅ RIGHT
public interface CustomerRepository { ... }
// Implementation in infrastructure/ can use @Repository
```

### 3. Controller Placement

`@RestController` can only exist in `infrastructure.web`.

---

## How To: Common Tasks

### Add a new outbound integration

1. Define the port interface in `application/port/out/`:
   ```java
   public interface CreditCheckService {
       CreditCheckResult check(String idNumber);
       record CreditCheckResult(boolean approved, int score) {}
   }
   ```

2. Create a mock adapter in `infrastructure/adapter/mock/`:
   ```java
   @Component
   @Profile("dev")
   public class MockCreditCheckAdapter implements CreditCheckService {
       @Override
       public CreditCheckResult check(String idNumber) {
           return new CreditCheckResult(true, 750);
       }
   }
   ```

3. Create the real adapter (later) in `infrastructure/adapter/`:
   ```java
   @Component
   @Profile("!dev")
   public class HttpCreditCheckAdapter implements CreditCheckService { ... }
   ```

### Add a new domain exception

1. Extend `DomainException` in `domain/exception/`:
   ```java
   public class CreditCheckFailedException extends DomainException {
       public CreditCheckFailedException(String reason) {
           super("CREDIT_CHECK_FAILED", reason);
       }
   }
   ```

2. Add handler mapping in `ApiExceptionHandler` (infrastructure layer)

3. Write tests in `domain/exception/DomainExceptionTest`

### Add a Flyway migration

Create a file in `src/main/resources/db/migration/`:

```
V007__description_of_change.sql
```

**Naming rules**:
- `V` prefix + sequential number + `__` + description
- Use `IF NOT EXISTS` / `IF EXISTS` for safety
- Never modify an existing migration file

### Add a custom validator

1. Create annotation in `infrastructure/validation/`:
   ```java
   @Target({ElementType.FIELD})
   @Retention(RetentionPolicy.RUNTIME)
   @Constraint(validatedBy = MyValidator.class)
   public @interface MyValidation { ... }
   ```

2. Create validator class implementing `ConstraintValidator`

3. Write tests (see existing `SaIdNumberValidatorTest` for patterns)

---

## Testing Conventions

### Test Structure

```java
@DisplayName("ClassName")
class ClassNameTest {

    @Nested
    @DisplayName("methodName")
    class MethodNameTests {

        @Test
        @DisplayName("scenario description")
        void methodName_scenario_expectedBehavior() {
            // Arrange
            // Act
            // Assert
        }
    }
}
```

### Test Naming

`methodName_scenario_expectedBehavior()`

Examples:
- `save_newEntity_persistsAndGeneratesId()`
- `validate_nullInput_throwsIllegalArgument()`
- `findById_nonExistent_returnsEmpty()`

### Test Types

| Type | Location | Annotation | Speed |
|------|----------|-----------|-------|
| Unit tests | `*Test.java` | `@DisplayName` | Fast (~ms) |
| Integration tests | `*IntegrationTest.java` | `@SpringBootTest` | Slow (~s) |
| Architecture tests | `ArchitectureTest.java` | ArchUnit imports | Fast (~ms) |

### Assertions

Use **AssertJ** (not JUnit assertions):

```java
// ✅ RIGHT
assertThat(result).isNotNull();
assertThat(list).hasSize(3).contains(expected);
assertThatThrownBy(() -> method()).isInstanceOf(IllegalArgumentException.class);

// ❌ WRONG
assertEquals(expected, actual);
assertNotNull(result);
```

---

## Code Quality Gates

These run automatically on `mvn verify`:

| Tool | What It Checks | Fix |
|------|---------------|-----|
| **Spotless** | Code formatting | `mvn spotless:apply` |
| **SpotBugs** | Common bug patterns | Fix the code |
| **PMD** | Best practices, error-prone patterns | Fix the code |
| **JaCoCo** | Code coverage ≥ 50% | Write more tests |
| **Enforcer** | Java 21+, Maven 3.8+, clean deps | Fix environment |

### Coverage

Current threshold: **50%** (target: 80% once business logic lands).  
JaCoCo report: `target/site/jacoco/index.html` after `mvn verify`.

---

## Configuration Properties

All config lives in `application.yml` (base) with profile-specific overrides.

### Key Properties

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | 8080 | HTTP port |
| `spring.threads.virtual.enabled` | true | Java 21 virtual threads |
| `spring.jpa.open-in-view` | false | OSIV disabled (best practice) |
| `http.client.connect-timeout-ms` | 5000 | Outbound HTTP connect timeout |
| `http.client.read-timeout-ms` | 10000 | Outbound HTTP read timeout |
| `aws.region` | af-south-1 | AWS region |
| `aws.endpoint` | (empty) | LocalStack override URL |

### Environment Variables (Production)

| Variable | Purpose |
|----------|---------|
| `DATABASE_URL` | PostgreSQL JDBC URL |
| `DATABASE_USERNAME` | DB username |
| `DATABASE_PASSWORD` | DB password |
| `SPRING_PROFILES_ACTIVE` | Active profile (dev/staging/prod) |

---

## Git Conventions

### Branch Strategy
- `master` — current development
- `speculative-patterns` — preserved pre-simplification code (534 tests, reference only)

### Commit Messages

Format: `type: description`

| Type | Use |
|------|-----|
| `feat:` | New feature/capability |
| `fix:` | Bug fix |
| `style:` | Formatting, no code change |
| `refactor:` | Code restructuring |
| `test:` | Adding/fixing tests |
| `docs:` | Documentation |
| `chore:` | Build/tooling changes |
| `simplify:` | Removing speculative code |

---

## What NOT To Do

These are project-level rules, not just suggestions. Read `AGENTS.md` for the full list.

1. **Do NOT create business domain classes** (Customer, Application, Document) until Day 1 spec
2. **Do NOT hard-code business constants** (age limits, amounts, status values)
3. **Do NOT design API endpoints** until the product spec defines them
4. **Do NOT design database schema** until the domain model is agreed
5. **Do NOT make architectural decisions** without an ADR — document options, present to team
6. **Do NOT use `@Autowired` field injection** — use constructor injection
7. **Do NOT use `System.out.println`** — use SLF4J via `@Slf4j` or `LoggerFactory`
8. **Do NOT suppress warnings** without an explanatory comment
9. **Do NOT commit `@Disabled` tests** — fix or delete them

---

## Key Files to Read First

| File | Why |
|------|-----|
| `AGENTS.md` | AI agent guidelines and decision framework |
| `docs/adr/ADR-001` through `ADR-005` | Pending architectural decisions |
| `ApiExceptionHandler.java` | How all errors are handled |
| `ArchitectureTest.java` | The 18 rules that enforce architecture |
| `BaseEntity.java` | How all entities get their ID, audit, versioning |
| `application.yml` | All configuration in one place |

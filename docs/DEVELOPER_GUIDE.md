# Developer Guide

**Audience**: New developers joining the team
**Last updated**: 2026-02-13
**Prerequisite**: Read [ARCHITECTURE.md](ARCHITECTURE.md) first

---

## Quick Start

### Prerequisites

- Java 21 (Eclipse Temurin recommended)
- Maven 3.8+ (3.9.12 verified)
- Docker Desktop (for PostgreSQL + LocalStack)
- VS Code with Java extension pack (or IntelliJ)

### First Run

```bash
# 1. Start infrastructure
cd customer-onboarding
docker compose up -d

# 2. Verify build (493 tests)
mvn clean verify

# 3. Run the application
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 4. Verify it's alive
curl http://localhost:8080/actuator/health
```

VS Code: Press **F5**. launch.json is pre-configured with the dev profile and database credentials.

### Swagger UI

Once running: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

No endpoints exist yet; you'll see the OpenAPI shell only.

---

## Build Commands

| Command | Purpose |
| --------- | --------- |
| `mvn clean verify` | Full build: compile, test, coverage, format, static analysis |
| `mvn test` | Tests only (493 tests, JaCoCo enforced at 90%) |
| `mvn spotless:apply` | Auto-format code (google-java-format) |
| `mvn spotless:check` | Check formatting without modifying files |
| `mvn verify -Psecurity-check` | OWASP dependency-check (CVSS >= 7 fails) |
| `docker compose up -d` | Start PostgreSQL 16 + LocalStack 3 |
| `docker compose down -v` | Stop and remove data volumes |

### Build Pipeline Breakdown

```text
mvn clean verify
├── enforcer        → Java 21+, Maven 3.8+, no banned deps
├── license         → Dependency license whitelist
├── compile         → javac -parameters
├── test            → 493 JUnit 5 tests
├── jacoco          → 90% line coverage minimum
├── spotless        → google-java-format 1.34.1
├── spotbugs        → Static bug detection
├── pmd             → Code quality rules
└── package         → Fat JAR
```

---

## Package Structure

```text
com.acmebank.onboarding
├── application/
│   └── port/
│       ├── in/                    # Inbound ports (awaiting Day 1)
│       └── out/                   # 8 outbound port interfaces
├── domain/
│   ├── exception/                 # DomainException (sealed), EntityNotFoundException (final)
│   └── model/                     # BaseEntity, SoftDeletable
└── infrastructure/
    ├── adapter/
    │   ├── aws/                   # AwsSecretsManagerAdapter (conditional on aws.region)
    │   └── mock/                  # 8 dev-profile mock adapters
    ├── config/                    # 9 Spring config classes
    ├── logging/                   # AuditEvent, AuditLogger, PiiMaskingConverter
    ├── security/                  # AuthenticationContext, SecurityContextHolder
    ├── validation/                # @SaIdNumber, @SaPhoneNumber + validators
    └── web/                       # Filters, response envelopes, versioning
        └── exception/             # ApiExceptionHandler
```

### Where to Put Things

| What you're building | Package |
| --------------------- | --------- |
| Use case / application service | `application.service` |
| Inbound port interface | `application.port.in` |
| Outbound port interface | `application.port.out` |
| Domain entity / value object | `domain.model` |
| Domain exception | `domain.exception` (update sealed `permits`) |
| REST controller | `infrastructure.web` |
| External service adapter | `infrastructure.adapter.<provider>` |
| Mock adapter (dev) | `infrastructure.adapter.mock` |
| Spring configuration | `infrastructure.config` |
| Custom validator | `infrastructure.validation` |

ArchUnit enforces these boundaries on every build. Violations fail the build.

---

## How-To Guides

### Add a New Outbound Port

1. Create the interface in `application.port.out`:

```java
public interface CreditCheckService {
    CreditScore check(String idNumber);
}
```

1. Create a mock adapter in `infrastructure.adapter.mock`:

```java
@Component
@Profile("dev")
public class MockCreditCheckAdapter implements CreditCheckService {
    @Override
    public CreditScore check(String idNumber) {
        return new CreditScore(750, "GOOD");
    }
}
```

1. Create a contract test in `test/.../application/`:

```java
class CreditCheckServiceTest {
    @Test
    void check_validId_returnsScore() { ... }

    @Test
    void check_unknownId_throwsEntityNotFoundException() { ... }
}
```

### Add a New Domain Exception

`DomainException` is sealed. You must update the `permits` clause:

```java
// In DomainException.java: add your new exception to permits
public sealed class DomainException extends RuntimeException
    permits EntityNotFoundException, YourNewException {
```

Then create the new exception:

```java
public final class YourNewException extends DomainException {
    public YourNewException(String message) {
        super("YOUR_ERROR_CODE", message);
    }
}
```

Then add the handler mapping in `ApiExceptionHandler`:

```java
@ExceptionHandler(YourNewException.class)
public ResponseEntity<ErrorResponse> handleYourException(
        YourNewException ex, WebRequest request) {
    return respond(HttpStatus.CONFLICT, "Your Error", ex.getMessage(), request);
}
```

### Add a New REST Controller

```java
@RestController
@ApiVersion(1)
@RequestMapping("/customers")
public class CustomerController {

    @GetMapping("/{id}")
    public ApiResponse<CustomerDto> getCustomer(@PathVariable UUID id) {
        // call use case
        return ApiResponse.success(dto);
    }
}
```

This produces endpoints under `/api/v1/customers/`. Error handling, correlation IDs, logging, and OWASP headers are applied automatically by the filter chain.

### Add a Flyway Migration

Create a new file in `src/main/resources/db/migration/`:

```text
V002__create_customer_table.sql
```

Naming: `V###__description.sql`. Sequential numbering. Never modify existing migrations.

### Add a Custom Validator

1. Create the annotation in `infrastructure.validation`:

```java
@Documented
@Constraint(validatedBy = MyValidator.class)
@Target({FIELD, PARAMETER})
@Retention(RUNTIME)
public @interface MyConstraint {
    String message() default "{my.constraint.message}";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
```

1. Create the validator:

```java
public class MyValidator implements ConstraintValidator<MyConstraint, String> {
    private static final Pattern PATTERN = Pattern.compile("...");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext ctx) {
        return value == null || PATTERN.matcher(value).matches();
    }
}
```

1. Add the message to `ValidationMessages.properties`.



---

## Testing

### Conventions

- **Framework**: JUnit 5 + AssertJ (use `assertThat`, never `assertEquals`)
- **Naming**: `methodName_scenario_expectedBehavior()`
- **Grouping**: `@Nested` + `@DisplayName` for logical test organization
- **Coverage**: JaCoCo 90% line minimum (build fails below this)
- **No `@Disabled`**: Fix or delete broken tests

### Test Types

| Type | Location | What it tests |
| ------ | ---------- | -------------- |
| Unit tests | `test/.../domain/`, `test/.../infrastructure/` | Individual classes in isolation |
| Contract tests | `test/.../application/` | Port interface contracts |
| Architecture tests | `test/.../architecture/` | 18 ArchUnit hexagonal rules |
| Integration tests | `test/.../infrastructure/` | Spring context, filter chains |
| Config tests | `test/.../infrastructure/config/` | YAML profile validation |
| Migration tests | `test/.../infrastructure/` | Flyway + Testcontainers PostgreSQL |

### Running Tests

```bash
# All tests
mvn test

# Single test class
mvn test -Dtest=ApiExceptionHandlerTest

# Single test method
mvn test -Dtest=ApiExceptionHandlerTest#handleDomainException_returnsHttp400

# Skip Docker-dependent tests (FlywayMigrationTest)
# These skip automatically via @Testcontainers(disabledWithoutDocker=true)
```

### Writing a Test

```java
class CustomerServiceTest {

    @Nested
    @DisplayName("createCustomer")
    class CreateCustomer {

        @Test
        void createCustomer_validInput_returnsCustomer() {
            // Arrange
            var input = new CreateCustomerCommand("John", "Doe");

            // Act
            var result = service.createCustomer(input);

            // Assert
            assertThat(result.firstName()).isEqualTo("John");
        }

        @Test
        void createCustomer_nullName_throwsDomainException() {
            assertThatThrownBy(() -> service.createCustomer(null))
                .isInstanceOf(DomainException.class);
        }
    }
}
```

---

## Configuration

### Spring Profiles

| Profile | Use | Activated by |
| --------- | ----- | ------------- |
| (none) | Base config | Always loaded |
| `dev` | Local development | `SPRING_PROFILES_ACTIVE=dev` or launch.json |
| `staging` | Pre-production | Environment variable |
| `prod` | Production | Environment variable |
| `test` | Unit tests | `@SpringBootTest` or test `application.yml` |

### Key Configuration Properties

| Property | Base | Dev | Staging | Prod |
| ---------- | ------ | ----- | --------- | ------ |
| `server.port` | 8080 | 8080 | 8080 | 8080 |
| `management.server.port` | - | - | 9090 | 9090 |
| `spring.threads.virtual.enabled` | true | - | - | - |
| `spring.datasource.hikari.maximum-pool-size` | - | 10 | 50 | 100 |
| `cors.allowed-origins` | [] | localhost:3000 | staging domain | acmebankbank.co.za |
| `aws.region` | - | af-south-1 | (real) | (real) |
| `aws.endpoint` | - | localhost:4566 | (real) | (real) |

### Environment Variables

Required at runtime (not in dev; launch.json provides them):

| Variable | Purpose |
| ---------- | --------- |
| `DATABASE_URL` | JDBC connection string |
| `DATABASE_USERNAME` | Database user |
| `DATABASE_PASSWORD` | Database password |
| `SPRING_PROFILES_ACTIVE` | Active profile |

---

## Code Standards (Enforced)

| Rule | Enforcement |
| ------ | ------------ |
| google-java-format | Spotless (build fails on violation) |
| No field injection | ArchUnit rule |
| No Spring in domain | ArchUnit rule |
| No raw types | PMD |
| Max method length 50 lines | PMD |
| Max class length 300 lines | PMD |
| Cyclomatic complexity < 15 | PMD |
| No `System.out.println` | SpotBugs |
| No suppressed warnings without comment | PMD |
| Constructor injection only | Convention (no `@Autowired` on fields) |

Run `mvn spotless:apply` before committing to auto-format.

---

## Docker

### Local Development

```bash
docker compose up -d          # Start PostgreSQL + LocalStack
docker compose logs -f        # Follow logs
docker compose down -v        # Stop and clean volumes
```

### Building the Application Image

```bash
docker build -t customer-onboarding .
docker run -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5432/onboarding_dev \
  -e DATABASE_USERNAME=postgres \
  -e DATABASE_PASSWORD=postgres \
  -e SPRING_PROFILES_ACTIVE=dev \
  customer-onboarding
```

The Dockerfile uses a 3-stage build:

1. **Build** (Temurin JDK 21): Maven compile + test
2. **JRE** (Temurin JDK 21): jlink custom runtime (~80MB)
3. **Runtime** (Alpine 3.21): Non-root user, ZGC, 75% RAM

---

## Documentation

| Document | Purpose |
| ---------- | --------- |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Architecture overview, package map, cross-cutting concerns |
| [TECHNICAL_OVERVIEW.md](TECHNICAL_OVERVIEW.md) | Deep technical reference for all components |
| [DEVELOPER_GUIDE.md](DEVELOPER_GUIDE.md) | This file -- onboarding and how-to guides |
| [mental_model.md](mental_model.md) | AI agent context document (source of truth for repo state) |
| [checklist.md](checklist.md) | Implementation checklist and progress tracking |
| [adr/](adr/) | Architecture Decision Records (5 ADRs) |

---

## Troubleshooting

### Build fails with Spotless error

```bash
mvn spotless:apply   # Auto-fix formatting
mvn verify           # Rebuild
```

### FlywayMigrationTest skipped

This test requires Docker. It skips gracefully via `@Testcontainers(disabledWithoutDocker = true)`. Start Docker Desktop to run it.

### Port 5432 already in use

```bash
docker compose down
docker compose up -d
```

Or check for other PostgreSQL instances: `netstat -ano | findstr 5432` (Windows).

### JaCoCo coverage below 90%

Check the report at `target/site/jacoco/index.html` after `mvn verify`. Every public method needs at least a happy-path test.

### ArchUnit test fails

You likely placed a class in the wrong package. Check [ARCHITECTURE.md](ARCHITECTURE.md) package map and the "Where to Put Things" table above.

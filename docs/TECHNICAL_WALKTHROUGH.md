# Technical Walkthrough

**Audience**: Engineering team (all 4 developers)
**Prerequisite**: Local environment set up, `mvn clean verify` passing
**Updated**: 2026-02-16

---

## 1. Repository Tour

Open the project in your IDE. Here is what you are looking at.

```text
customer-onboarding/
  src/main/java/com/acmebank/onboarding/
    application/port/in/           -- Inbound port interfaces (empty, waiting for use cases)
    application/port/out/          -- 8 outbound port interfaces (the contracts adapters implement)
    domain/exception/              -- DomainException (sealed) + EntityNotFoundException (final)
    domain/model/                  -- BaseEntity, SoftDeletable
    infrastructure/adapter/aws/    -- AwsSecretsManagerAdapter (the only real AWS adapter)
    infrastructure/adapter/mock/   -- 8 dev-profile mock adapters
    infrastructure/config/         -- 9 Spring config classes (@ConfigurationProperties records)
    infrastructure/logging/        -- AuditEvent, AuditLogger, PiiMaskingConverter
    infrastructure/security/       -- AuthenticationContext, SecurityContextHolder
    infrastructure/validation/     -- @SaIdNumber, @SaPhoneNumber (custom Jakarta validators)
    infrastructure/web/            -- Filters, ApiResponse, PagedResponse, ErrorResponse, ApiVersion
    infrastructure/web/exception/  -- ApiExceptionHandler (maps 11 exception types to HTTP status)
  src/main/resources/
    application.yml                -- Base config (shared across all profiles)
    application-dev.yml            -- Dev overrides (LocalStack, debug logging)
    application-staging.yml        -- Staging overrides (real AWS, port isolation)
    application-prod.yml           -- Production overrides (RDS, strict logging)
    db/migration/
      V001__create_audit_log.sql   -- The only migration so far
  src/test/java/                   -- 54 test files, 493 tests (1 skipped, 0 failures)
  docker-compose.yml               -- PostgreSQL 16 + LocalStack 3
  Dockerfile                       -- 3-stage build (JDK -> jlink JRE -> Alpine)
  pom.xml                          -- Maven config with all quality plugins
```

**Key rule**: code flows inward. Infrastructure depends on application and domain. Application depends on domain only. Domain depends on nothing. 18 ArchUnit rules enforce this on every build.

### What each layer owns

| Layer | Knows about | Does not know about |
| ----- | ---------- | ------------------- |
| Domain | Java standard library | Spring, HTTP, databases, AWS, JSON |
| Application | Domain types | Spring annotations, HTTP concerns, adapter implementations |
| Infrastructure | Everything | (this is where framework coupling lives) |

If you put a `@Component` annotation in a domain class, the build fails. If an application service imports a Spring class, the build fails. This is not a convention. It is a compiler-level constraint via ArchUnit.

---

## 2. The Life of a Request

Here is the exact sequence when an HTTP request hits the server. Every step happens automatically.

```text
Client sends POST /api/v1/registrations
  |
  v
WebSecurityConfig
  - Injects OWASP response headers (CSP, HSTS, X-Frame-Options, etc.)
  - Applies CORS policy from the active Spring profile
  - Checks against deny-by-default access rules
  |
  v
CorrelationIdFilter (Ordered.HIGHEST_PRECEDENCE)
  - Reads X-Correlation-ID from the request header
  - If missing or invalid: generates a UUID
  - Stores in SLF4J MDC (every log line includes it from here on)
  - Echoes in the response header
  |
  v
IdempotencyFilter (POST, PUT, PATCH only)
  - Reads Idempotency-Key header
  - Checks the IdempotencyStore port
  - If duplicate: returns cached response immediately (no further processing)
  - If new: proceeds, then caches the response for future replay
  |
  v
RequestMetricsFilter
  - Starts a Micrometer timer
  - Records http.server.requests with tags: method, normalised URI, status
  - UUID path segments are replaced with {id} to prevent metric cardinality explosion
  |
  v
RequestResponseLoggingFilter
  - Logs method, URI, content type, and body at DEBUG level
  - PII in the log message is automatically masked by PiiMaskingConverter
  |
  v
Spring Security
  - Currently: deny-by-default (only actuator endpoints are permitted)
  - After ADR-005: JWT/IDP token validation will happen here
  |
  v
Your Controller (you write this)
  - @Valid triggers Jakarta Bean Validation on the request body
  - Delegates to an application service
  - Returns ApiResponse<T>
  |
  v
ApiExceptionHandler (if anything throws)
  - Maps the exception class to an HTTP status code
  - Builds an ErrorResponse with correlation ID, timestamp, field errors
  - Stack traces never reach the client
```

The developer writes the controller and the service. Everything above and below it is automatic.

---

## 3. Your First Feature (Tutorial)

This is a walkthrough of what implementing a real feature looks like. We will use "register a new customer" as the example. Do not build this yet (we do not have requirements). This is to demonstrate the pattern.

### Step 1: Define the inbound port

Create `application/port/in/RegisterCustomer.java`:

```java
package com.acmebank.onboarding.application.port.in;

/**
 * Use case: register a new customer for onboarding.
 */
public interface RegisterCustomer {
    RegistrationResult register(RegistrationRequest request);
}
```

Create the request and result records in `domain/model/`:

```java
package com.acmebank.onboarding.domain.model;

import com.acmebank.onboarding.infrastructure.validation.SaIdNumber;
import jakarta.validation.constraints.NotBlank;

public record RegistrationRequest(
    @NotBlank String firstName,
    @NotBlank String lastName,
    @SaIdNumber String idNumber
) {}
```

```java
package com.acmebank.onboarding.domain.model;

import java.util.UUID;

public record RegistrationResult(UUID applicationId, String status) {}
```

### Step 2: Implement the service

Create `application/service/RegisterCustomerService.java`:

```java
package com.acmebank.onboarding.application.service;

import com.acmebank.onboarding.application.port.in.RegisterCustomer;
import com.acmebank.onboarding.application.port.out.IdentityVerification;
import com.acmebank.onboarding.domain.model.RegistrationRequest;
import com.acmebank.onboarding.domain.model.RegistrationResult;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class RegisterCustomerService implements RegisterCustomer {

    private final IdentityVerification identityVerification;

    public RegisterCustomerService(IdentityVerification identityVerification) {
        this.identityVerification = identityVerification;
    }

    @Override
    public RegistrationResult register(RegistrationRequest request) {
        var verification = identityVerification.verifyIdentity(request.idNumber());

        if (verification.status() != IdentityVerification.VerificationStatus.VERIFIED) {
            throw new IdentityVerificationFailedException(
                request.idNumber(), verification.status().name());
        }

        // Save to repository, trigger downstream processes...
        return new RegistrationResult(UUID.randomUUID(), "SUBMITTED");
    }
}
```

Notice: the service injects `IdentityVerification` (an outbound port). In dev, the mock adapter handles it. In production, a real DHA adapter will. The service does not know or care which one.

### Step 3: Expose the endpoint

Create `infrastructure/web/RegistrationController.java`:

```java
package com.acmebank.onboarding.infrastructure.web;

import com.acmebank.onboarding.api.ApiVersion;
import com.acmebank.onboarding.application.port.in.RegisterCustomer;
import com.acmebank.onboarding.domain.model.RegistrationRequest;
import com.acmebank.onboarding.domain.model.RegistrationResult;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ApiVersion(1)
public class RegistrationController {

    private final RegisterCustomer registerCustomer;

    public RegistrationController(RegisterCustomer registerCustomer) {
        this.registerCustomer = registerCustomer;
    }

    @PostMapping("/registrations")
    public ResponseEntity<ApiResponse<RegistrationResult>> register(
            @Valid @RequestBody RegistrationRequest request) {
        RegistrationResult result = registerCustomer.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(result));
    }
}
```

The `@ApiVersion(1)` annotation makes this available at `/api/v1/registrations`. The `@Valid` annotation triggers the `@SaIdNumber` validator on the ID number field. If validation fails, `ApiExceptionHandler` catches the `MethodArgumentNotValidException` and returns a 400 with field-level errors.

### Step 4: Write tests

```java
package com.acmebank.onboarding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.acmebank.onboarding.application.port.out.IdentityVerification;
import com.acmebank.onboarding.domain.model.RegistrationRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("RegisterCustomerService")
class RegisterCustomerServiceTest {

    private final IdentityVerification identityVerification = mock(IdentityVerification.class);
    private final RegisterCustomerService service = new RegisterCustomerService(identityVerification);

    @Nested
    @DisplayName("register")
    class Register {

        @Test
        @DisplayName("verified identity returns SUBMITTED status")
        void register_verifiedIdentity_returnsSubmitted() {
            var request = new RegistrationRequest("John", "Doe", "8001015009087");
            when(identityVerification.verifyIdentity("8001015009087"))
                .thenReturn(new IdentityVerification.VerificationResult(
                    IdentityVerification.VerificationStatus.VERIFIED, "ref-123", 1.0));

            var result = service.register(request);

            assertThat(result.status()).isEqualTo("SUBMITTED");
            assertThat(result.applicationId()).isNotNull();
        }

        @Test
        @DisplayName("unverified identity throws exception")
        void register_notVerified_throwsException() {
            var request = new RegistrationRequest("John", "Doe", "8001015009087");
            when(identityVerification.verifyIdentity("8001015009087"))
                .thenReturn(new IdentityVerification.VerificationResult(
                    IdentityVerification.VerificationStatus.NOT_FOUND, "ref-456", 0.0));

            assertThatThrownBy(() -> service.register(request))
                .isInstanceOf(IdentityVerificationFailedException.class);
        }
    }
}
```

Test conventions:

- `methodName_scenario_expectedBehavior()` naming
- `@Nested` + `@DisplayName` for grouping
- AssertJ `assertThat()` for all assertions (never `assertEquals`)
- Mock outbound ports, not the service under test

---

## 4. ArchUnit Rules

There are 18 rules in the architecture test. Here are the ones you will encounter most often:

| Rule | What it prevents | Error you will see |
| ---- | --------------- | ------------------- |
| Domain has no Spring imports | `@Component` in a domain class | "Class resides in domain but has Spring dependency" |
| Ports are pure Java | `@Autowired` in a port interface | "Class in port package has Spring annotation" |
| Controllers only in `web/` | A `@RestController` in the wrong package | "RestController found outside infrastructure.web" |
| No layer cycles | Service A -> Service B -> Service A | "Cycle detected between packages" |
| Naming conventions | A class ending in `Adapter` outside adapter package | "Adapter class in wrong package" |

When a rule fires, the build fails with a clear message. Fix the violation; do not suppress the rule.

---

## 5. Configuration

All configuration uses `@ConfigurationProperties` records with `@Validated`. No `@Value` annotations.

### Profile-specific overrides

```text
application.yml          -- Shared defaults
application-dev.yml      -- Docker PostgreSQL, LocalStack, DEBUG logging
application-staging.yml  -- RDS, real AWS (af-south-1), management port 9090
application-prod.yml     -- Multi-AZ RDS, WARN logging, management port 9090
application.yml (test)   -- H2 in PostgreSQL mode, mock adapters
```

Each profile inherits from the base and overrides only what differs. The `ProfileConfigurationTest` class validates that all five YAML files parse correctly and contain the expected values for their environment.

### Adding a new config property

1. Create a `@ConfigurationProperties` record:

```java
@Validated
@ConfigurationProperties(prefix = "myfeature")
public record MyFeatureProperties(
    @NotNull @Min(1) int maxRetries,
    @NotNull Duration timeout
) {}
```

1. Add the values to `application.yml`:

```yaml
myfeature:
  max-retries: 3
  timeout: 5s
```

1. Constructor-inject wherever you need it. Spring binds and validates automatically.

---

## 6. Testing

### What we test and how

| Category | Tool | Tag | Runs in CI |
| -------- | ---- | --- | ---------- |
| Domain logic, port contracts | JUnit 5 + AssertJ | (none) | Yes |
| Application services | JUnit 5 + Mockito | (none) | Yes |
| Architecture rules | ArchUnit | (none) | Yes |
| Database migrations | Testcontainers + PostgreSQL | (none, skips without Docker) | Yes |
| Profile configs | YAML loader (no Spring context) | (none) | Yes |
| Filter chain, security | @SpringBootTest + TestRestTemplate | (none) | Yes |

### Coverage

JaCoCo enforces 90% line coverage. The build fails below that threshold. Current coverage: 91% line, 96% instruction.

Exclusions: Spring Boot application class, DTOs with no logic.

### Running tests

```bash
# All tests
mvn test

# A specific test class
mvn test -Dtest="CorrelationIdFilterTest"

# A specific test method
mvn test -Dtest="CorrelationIdFilterTest#doFilterInternal_noHeader_generatesCorrelationId"

# All tests in a package
mvn test -Dtest="com.acmebank.onboarding.infrastructure.web.**"

# Only architecture tests
mvn test -Dtest="ArchitectureTest"

# Full build with coverage report (open target/site/jacoco/index.html)
mvn verify -Dspotless.check.skip=true
```

Do not run `mvn spotless:apply`. It has a known bug that duplicates imports. The CI pipeline checks formatting; fix violations manually in your IDE.

---

## 7. Local Development

### First-time setup

```bash
# Prerequisites: Java 21, Maven 3.8+, Docker Desktop

cd customer-onboarding
docker compose up -d                                  # PostgreSQL + LocalStack
mvn clean verify -Dspotless.check.skip=true           # Build + test (should show BUILD SUCCESS)
mvn spring-boot:run -Dspring-boot.run.profiles=dev    # Start the app
```

Or press F5 in VS Code. The `launch.json` is pre-configured with the dev profile and database credentials.

### Verify it works

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP","groups":["liveness","readiness"]}

curl http://localhost:8080/swagger-ui.html
# Opens the OpenAPI UI (no endpoints listed yet)

curl -v http://localhost:8080/api/v1/anything
# Returns 403 Forbidden with JSON ErrorResponse (deny-by-default)
# Look for these response headers:
#   X-Correlation-ID: <uuid>
#   X-Content-Type-Options: nosniff
#   X-Frame-Options: DENY
#   Strict-Transport-Security: max-age=31536000
#   Content-Security-Policy: default-src 'self'
```

### Docker services

| Service | Port | Purpose |
| ------- | ---- | ------- |
| PostgreSQL 16 | 5432 | Primary database (user: onboarding, pass: onboarding_dev) |
| LocalStack 3 | 4566 | AWS service mocks (Secrets Manager, S3) |
| pgAdmin 4 | 5050 | Database UI (start with `docker compose --profile tools up -d`) |

### Environment variables

The dev profile uses hardcoded credentials (Docker Compose provides them). In staging/prod, these are injected as environment variables:

| Variable | Purpose |
| -------- | ------- |
| `DATABASE_URL` | JDBC connection string |
| `DATABASE_USER` | Database username |
| `DATABASE_PASSWORD` | Database password |
| `AWS_REGION` | AWS region (af-south-1) |

---

## 8. CI/CD Pipeline

Five gates in `.github/workflows/quality-gates.yml`. All must pass.

| Gate | What fails the build |
| ---- | --------------------- |
| Build | Java < 21, Maven < 3.8, banned dependencies, SNAPSHOT deps in release |
| Test | Any test failure, line coverage below 90% |
| Quality | Formatting violations (Spotless), SpotBugs findings, PMD violations |
| Security | Any dependency with CVSS >= 7.0 (OWASP dependency-check) |
| Container | Docker build failure, Trivy HIGH/CRITICAL, startup smoke test failure |

The Security gate runs OWASP dependency-check against the NVD database. Spring Boot 3.4.13 resolved all critical CVEs (Tomcat, Netty). Five low-severity findings remain, all below the CVSS 7.0 threshold.

### Running quality checks locally

```bash
mvn verify                                    # All gates except Container
mvn verify -Psecurity-check                   # Include OWASP dependency scan (~2 min)
docker build -t onboarding .                  # Container gate
docker run --rm onboarding                    # Smoke test
```

---

## 9. Observability

### Logs

All logs are structured JSON via `logstash-logback-encoder`. Every entry includes the correlation ID from MDC.

PII masking happens at the Logback encoder level via `PiiMaskingConverter`:

- 13-digit numbers matching SA ID pattern -> `[ID:REDACTED]`
- Phone numbers with +27/0 prefix -> `[PHONE:REDACTED]`
- Email addresses -> `[EMAIL:REDACTED]`

This is automatic. You cannot accidentally log PII even if you pass it directly to `logger.info()`.

### Metrics

`RequestMetricsFilter` records `http.server.requests` with tags:

- `method` (GET, POST, etc.)
- `uri` (normalised: UUIDs replaced with `{id}`, numeric segments replaced)
- `status` (200, 400, 403, 404, 500)

Prometheus scrapes from `/actuator/prometheus`.

### Available metrics

| Metric | Tags | What It Measures |
| ------ | ---- | ---------------- |
| `http.server.requests` | method, uri, status | Request count and latency (p50, p95, p99) |
| `jvm.memory.used` | area (heap, nonheap) | JVM memory usage |
| `jvm.gc.pause` | action, cause | Garbage collection pauses |
| `hikaricp.connections.active` | pool | Active database connections |
| `hikaricp.connections.pending` | pool | Threads waiting for a connection |
| `process.cpu.usage` | (none) | Process CPU utilisation |
| `system.cpu.usage` | (none) | System-wide CPU utilisation |

### Audit trail

`AuditLogger` produces structured events:

```java
auditLogger.log(AuditEvent.success("CUSTOMER_REGISTERED", userId, applicationId));
auditLogger.log(AuditEvent.failure("IDENTITY_CHECK", userId, idNumber));
auditLogger.log(AuditEvent.denied("DOCUMENT_DOWNLOAD", userId, documentId));
```

Each event includes: action, actor, outcome (SUCCESS/FAILURE/DENIED), resource type, resource ID, and optional metadata. Written to the `AUDIT` Logback logger with `StructuredArguments.fields()`.

---

## 10. Homework (Before Day 1)

Complete these before the first requirements session:

1. **Clone and build**: `git clone`, `docker compose up -d`, `mvn clean verify -Dspotless.check.skip=true`. Screenshot the BUILD SUCCESS output.

2. **Read the ArchUnit tests**: Open `ArchitectureTest.java`. Read each rule and understand what it enforces. Try adding `@Component` to `BaseEntity` and see the build fail. Revert.

3. **Trace a request**: Start the app with `mvn spring-boot:run -Dspring-boot.run.profiles=dev`. Send a request with a correlation ID:

   ```bash
   curl -H "X-Correlation-ID: my-trace-123" http://localhost:8080/actuator/info
   ```

   Check the console logs for `my-trace-123` in the JSON output.

4. **Read the mock adapters**: Open any mock adapter (e.g., `MockIdentityVerificationAdapter`). Understand what scenarios it simulates and how you would write a test against it without any external services.

5. **Skim the ADRs**: Read each ADR in `docs/adr/`. For each "Proposed" ADR, think about which option you would choose and why. Bring your opinions to the kickoff.

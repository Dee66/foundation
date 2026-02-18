# Customer Onboarding Backend

Production-ready backend platform for customer onboarding system. Hexagonal architecture, banking-grade infrastructure, and operational tooling, built for a 4-developer team to ship features the moment requirements are confirmed.

---

## The Approach

Customer onboarding at a South African bank requires identity verification against DHA, biometric liveness detection, document handling, virus scanning, and notifications, all under FICA obligations, POPIA data residency rules, and the expectation of a complete regulatory audit trail. The cost of getting any of these wrong ranges from rework to regulatory action.

Teams that start with feature code and bolt on security, compliance, and operational tooling afterwards face a predictable trajectory: fast early progress, followed by months of retrofitting as PII leaks into logs, error responses diverge across endpoints, and audit finds gaps that require architectural changes to fix. The deeper the feature code, the more expensive the fix.

This repository solves that problem by sequencing the work correctly. Every cross-cutting concern a banking backend needs -- security headers, PII masking, structured logging, error handling, request tracing, idempotency, metrics, input validation, audit trails, database infrastructure, containerisation, and CI/CD -- is built, tested, and enforced by the build pipeline before the first line of business logic is written.

When requirements arrive, developers write features. The platform handles everything around them.

## What the Platform Delivers

62 production files. 493 tests. 90% code coverage. No speculative business logic.

| Concern | Solution | Enforcement |
|---------|----------|-------------|
| **Architecture** | Hexagonal (Ports & Adapters): domain logic is pure, adapters are swappable | 18 ArchUnit rules; build fails on violation |
| **Security** | OWASP headers, CORS, deny-by-default access control | Spring Security DSL + integration tests |
| **Compliance** | af-south-1 data residency, PII redaction, structured audit events | PII masked at Logback level, never reaches storage |
| **Error handling** | Sealed exception hierarchy → consistent JSON error responses | 11 exception types mapped to correct HTTP status codes |
| **Request tracing** | Correlation ID on every request, log entry, and error response | Filter chain + MDC propagation, fully automatic |
| **Idempotency** | POST/PUT/PATCH deduplication via `Idempotency-Key` header | Filter with pluggable backend store |
| **Observability** | Structured JSON logs, Micrometer metrics, Prometheus endpoint | Every request metered, every log line machine-parseable |
| **Validation** | SA ID numbers (13 digits, date of birth, citizenship digit, Luhn mod-10 checksum), SA phone numbers | Reusable Jakarta constraint annotations |
| **Database** | PostgreSQL 16, Flyway migrations, connection pooling, audit fields | BaseEntity with UUID PK, optimistic locking, soft deletes |
| **Container** | 3-stage Docker build, ~80MB Alpine image, non-root user | CI gate: Docker build → Trivy scan → smoke test |
| **CI/CD** | 5 quality gates (build, test, quality, security, container) | GitHub Actions; every gate must pass |
| **API foundation** | Versioned endpoints, typed response envelopes, pagination | Annotation-driven: `@ApiVersion(1)` + `ApiResponse<T>` |

## How Features Plug In

Adding a feature is a three-step process. The platform handles everything else.

**1. Define the use case** -- an inbound port in `application/port/in/`

```java
public interface RegisterCustomer {
    RegistrationResult register(RegistrationRequest request);
}
```

**2. Implement business logic** -- a service that injects outbound ports

```java
@Service
public class RegisterCustomerService implements RegisterCustomer {
    private final IdentityVerification identityVerification;
    private final DocumentStorage documentStorage;
    // The platform wires the correct adapter per environment
}
```

**3. Expose the endpoint** -- a controller that delegates and returns

```java
@RestController @ApiVersion(1)
public class RegistrationController {
    @PostMapping("/registrations")
    public ApiResponse<RegistrationResult> register(
            @Valid @RequestBody RegistrationRequest req) {
        return ApiResponse.created(service.register(req));
    }
}
```

From the first request, that endpoint has correlation tracking, PII-masked logging, security headers, consistent error responses, request metrics, idempotency protection, and architecture enforcement. None of it written by the developer.

## Quick Start

```bash
cd customer-onboarding
docker compose up -d                                  # PostgreSQL + LocalStack
mvn clean verify                                      # 493 tests + all quality gates
mvn spring-boot:run -Dspring-boot.run.profiles=dev    # Run locally
curl http://localhost:8080/actuator/health             # Verify
```

## Documentation

| Document | Audience | Depth |
|----------|----------|-------|
| **This file** | Everyone | Value proposition and approach |
| [Architecture](docs/ARCHITECTURE.md) | Tech leads, architects | Design decisions, request lifecycle, integration points |
| [Technical Overview](docs/TECHNICAL_OVERVIEW.md) | Developers | Complete technical reference, every component and configuration |
| [Developer Guide](docs/DEVELOPER_GUIDE.md) | Contributors | Local setup, conventions, day-to-day workflows |

## Technology

Java 21 · Spring Boot 3.4.13 · PostgreSQL 16 · AWS (af-south-1) · Docker · GitHub Actions

---

*No API endpoints, domain entities, or business rules exist yet. That's deliberate. The platform absorbs requirements, not guesses at them.*

# Kickoff Presentation

**Format**: Markdown slides (render with Marp, Slidev, or present from the document directly)
**Duration**: 20-25 minutes + discussion
**Audience**: Full team (developers + tech lead + product owner)

---

<!-- slide 1 -->
## Customer Onboarding Backend

### Where We Are and What Comes Next

Team kickoff -- 2026

---

<!-- slide 2 -->
## Why This Approach?

**The risk we are avoiding:**

Most teams start with features and bolt on infrastructure later. That creates:

- **Security debt:** PII in logs discovered in production
- **Operational blindness:** No correlation IDs when incidents happen
- **Compliance gaps:** Audit trails retrofitted under regulator pressure
- **Rework cost:** 6-12 weeks fixing what should have been built first

This platform eliminates that risk. When requirements arrive, we write features. Security, compliance, and operational tooling are already built.

---

<!-- slide 3 -->
## What We Built

A production-ready backend platform for customer onboarding. Zero business logic, by design.

**The numbers:**

| Metric | Value |
| -------- | ------- |
| Production source files | 62 |
| Test files | 54 |
| Tests | 493 (1 skipped, 0 failures) |
| Code coverage | 90% (JaCoCo enforced) |
| SpotBugs warnings | 0 |
| PMD violations | 0 |
| Known CVEs >= CVSS 7.0 | 0 |

**The point**: when requirements arrive, every endpoint we build inherits security headers, PII masking, correlation tracking, metrics, idempotency, error handling, and architecture enforcement from its first request. We write business logic. The platform handles the rest.

---

<!-- slide 4 -->
## Architecture

Hexagonal (Ports & Adapters). 18 ArchUnit rules enforce layer boundaries on every build.

```text
                  ┌─────────────────────┐
                  │     Domain Layer    │
                  │  (pure Java, no     │
                  │   Spring, no HTTP)  │
                  └──────────┬──────────┘
                             │
                  ┌──────────┴──────────┐
                  │  Application Layer  │
                  │  (use case ports)   │
                  └──────────┬──────────┘
                             │
                  ┌──────────┴──────────┐
                  │ Infrastructure Layer│
                  │  (adapters, filters,│
                  │   config, Spring)   │
                  └─────────────────────┘
```

**Why this matters**:

- Swap mock adapters for real ones without touching business logic
- Test everything without AWS accounts or network access
- A new DHA API version? Change one adapter. Domain code untouched.

---

<!-- slide 5 -->
## What a Feature Looks Like

**Without the platform (even with @Valid):**

```java
@PostMapping("/registrations")
public ResponseEntity<RegistrationResult> register(@Valid @RequestBody RegistrationRequest req) {
    // PII logged in plain text — found in POPIA audit, sprint 14
    log.info("Registering customer: idNumber={}, mobile={}", req.idNumber(), req.mobileNumber());

    RegistrationResult result = service.register(req);

    // Error shape differs from the endpoint your colleague wrote last week
    // No correlation ID, no metrics, no timing — blind in production
    return ResponseEntity.ok(result);
}
```

**With the platform:**

```java
// 1. Declare the contract — validation is fully in the type
public record RegistrationRequest(
    @SaIdNumber String idNumber,           // 13 digits, date, citizenship, Luhn
    @SaPhoneNumber String mobileNumber,    // SA format, exactly 9 digits after prefix
    @NotBlank String firstName,
    @NotBlank String surname
) {}

// 2. Write the endpoint
@PostMapping("/registrations")
public ApiResponse<RegistrationResult> register(@Valid @RequestBody RegistrationRequest req) {
    return ApiResponse.created(service.register(req));
}
// Invalid SA ID? Rejected before the method body executes.
// PII in logs? Masked automatically by PiiMaskingConverter.
// Errors? Consistent ErrorResponse with correlation ID every time.
```

**3 files. Zero boilerplate. Production-ready from the first request.**

---

<!-- slide 6 -->
## External Integrations

Eight outbound ports. All have mock adapters for local development.

| Service | Mock behaviour | Production adapter |
| --------- | --------------- | ------------------- |
| DHA Identity | 6 outcomes by ID suffix (verified, not found, deceased, timeout, error, unavailable) | Needs provider selection (XDS?) |
| Biometrics | Always returns match | Needs data residency decision (Rekognition not in af-south-1) |
| Document Storage | In-memory map | S3 in af-south-1 |
| CIF Lookup | ID ending "1111" = existing customer | Needs API spec |
| Notifications | Logs to console | SNS/SES adapter |
| Virus Scanner | Always clean | Needs provider selection |
| Idempotency Store | ConcurrentHashMap | DynamoDB or Redis |
| Secrets Manager | Mock + real LocalStack adapter | AWS Secrets Manager |

When a real adapter is ready, it implements the port interface and registers with `@Profile`. No business logic changes.

**Why mock adapters matter:**

- Full test suite runs in 30 seconds (no network calls, no AWS)
- Developers work offline (airplane mode, VPN issues, no problem)
- Zero AWS costs during development (LocalStack for everything)
- Features can be built in parallel (DHA integration blocked? Keep coding with mocks)

---

<!-- slide 7 -->
## Decisions We Need From You

Four architectural decisions are documented, with options and trade-offs. None can be resolved without business or security input.

| Decision | Options | Cost of Delay |
| ---------- | --------- | --------------- |
| **Authentication** (ADR-005) | JWT / External IDP / mTLS / Hybrid | **High:** every endpoint is blocked until decided |
| **Module structure** (ADR-001) | Single module / Multi-module | Low: refactor later if needed |
| **Domain model** (ADR-003) | Anemic / Rich DDD / Hybrid | Low: depends on workflow complexity |
| **Async scope** (ADR-004) | REST-only / Event-driven hybrid | Medium: affects notification and document processing |

**Priority: resolve authentication first. Everything else can wait.**

---

<!-- slide 8 -->
## First Sprint Plan

**Before Day 1:**

- [ ] Product owner: bring the first use case with acceptance criteria
- [ ] Security team: confirm authentication approach (JWT, IDP, or hybrid?)
- [ ] All 4 devs: verify local environment works (`mvn clean verify` passes)
- [ ] Tech lead: review open ADRs and prepare to make decisions

**Day 1 sprint goals:**

1. Decide authentication strategy (unblocks all endpoints)
2. Implement the thinnest end-to-end slice: one customer journey, start to finish
3. Deploy to staging (prove the pipeline works)

**Definition of done for Sprint 1:**

- Mobile app can call one working endpoint
- Request flows through all platform filters (security, logging, metrics)
- Integration tests prove end-to-end functionality against mock adapters
- API contract documented in OpenAPI (visible in Swagger UI)

---

## Discussion

**For the team:**

- What is unclear about the architecture?
- Which ADR decision concerns you most?
- What is missing from the developer workflow?

**For the product owner:**

- Which use case should we build first?
- What is the MVP definition?
- What compliance constraints exist that we have not accounted for?

**For tech leadership:**

- What risks do you see that we have not addressed?
- What is your biggest concern for the first sprint?

Key documents for reference:

- [Architecture](ARCHITECTURE.md) -- design decisions and request lifecycle
- [Technical Walkthrough](TECHNICAL_WALKTHROUGH.md) -- hands-on guide for developers
- [Day 1 Questions](DAY1_REQUIREMENTS_QUESTIONS.md) -- stakeholder meeting prep
- [Quick Reference](QUICK_REFERENCE.md) -- one-page cheat sheet
- [Developer Guide](DEVELOPER_GUIDE.md) -- local setup and conventions

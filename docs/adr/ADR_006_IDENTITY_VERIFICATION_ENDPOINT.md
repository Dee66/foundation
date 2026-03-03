# ADR-006: Expose Identity Verification via HTTP Endpoint

**Status:** DRAFT  
**Date:** 2025-01-15  
**Deciders:** Tech Lead, Security Architect, Backend Team  
**Ticket:** ONBOARD-412

---

## Context

The customer-onboarding service already performs identity verification internally via the
`IdentityVerification` outbound port (`application/port/out/IdentityVerification.java`).
This is currently consumed only from within the service's own application flow.

External consumers (mobile app BFF, fraud-detection microservice, KYC orchestrator) need
to trigger identity verification on demand over HTTP, without being coupled to the
full onboarding workflow.

---

## Decision

Expose a new endpoint:

```
POST /api/v1/identity/verify
Content-Type: application/json

{ "idNumber": "<13-digit-SA-ID>" }
```

Response:

```json
{
  "status": 200,
  "data": {
    "verified": true,
    "status": "VERIFIED",
    "referenceNumber": "MOCK-OK-9087"
  }
}
```

---

## Architecture Constraints (ArchUnit-Enforced)

All four ArchUnit rules must remain green after this change:

| Rule | Implication for this feature |
|------|------------------------------|
| `restController_onlyInWeb` | `IdentityController` must live in `infrastructure.web`, not `adapter.incoming` |
| `application_doesNotDependOnInfrastructure` | `VerifyIdentityService` must NOT inject `AuditLogger` (infrastructure class) |
| `noSpringAnnotationsInPorts` | `VerifyIdentity` interface has no `@Component` / `@Service` |
| `domainMustNotDependOnOutsideLayers` | Command/Response records in `application.port.in` only (no Spring imports) |

---

## Implementation Plan

### New Files

| File | Package | Purpose |
|------|---------|---------|
| `application/port/in/VerifyIdentityCommand.java` | `com.acmebank.onboarding.application.port.in` | Inbound command record |
| `application/port/in/VerifyIdentityResponse.java` | `com.acmebank.onboarding.application.port.in` | Outbound response record |
| `application/port/in/VerifyIdentity.java` | `com.acmebank.onboarding.application.port.in` | Inbound port interface |
| `application/service/VerifyIdentityService.java` | `com.acmebank.onboarding.application.service` | @Service implementation |
| `infrastructure/web/IdentityController.java` | `com.acmebank.onboarding.infrastructure.web` | @RestController |

### Modified Files

| File | Change |
|------|--------|
| `infrastructure/config/WebSecurityConfig.java` | Add `/api/v1/identity/verify` to `permitAll()` matcher |

### Reused Existing Infrastructure

The following already exist and require **no changes**:

- `application/port/out/IdentityVerification.java` — outbound port interface with `verifyIdentity(String)` method
- `infrastructure/adapter/mock/MockIdentityVerificationAdapter.java` — `@Profile("dev")` mock with 6 routing scenarios
- `infrastructure/validation/SaIdNumber.java` + `SaIdNumberValidator.java` — validates 13-digit SA ID format + Luhn
- `infrastructure/web/ApiVersion.java` — `@ApiVersion(1)` annotation mapping to `/api/v1` prefix
- `infrastructure/web/ApiResponse.java` — standard response envelope `ApiResponse.ok(T)`
- `infrastructure/logging/AuditLogger.java` — audit trail component

---

## Mock Adapter Routing (dev profile)

`MockIdentityVerificationAdapter` routes by last-4 digits of the SA ID number:

| Last 4 digits | Status |
|---------------|--------|
| `0000` | `NOT_FOUND` |
| `9999` | `DECEASED` |
| `8888` | `PROVIDER_UNAVAILABLE` |
| `7777` | `TIMEOUT` |
| `6666` | `ERROR` |
| anything else | `VERIFIED` |

Use SA ID `8001015009087` (Luhn-valid, ends in `9087`) for the VERIFIED happy-path demo.

---

## Security

- Endpoint is unauthenticated (permitAll) for the initial release.
- All calls are audit-logged with action `VERIFY_IDENTITY` to the audit log table.
- PII masking is applied in log output by `MaskingConverter` (already configured in `logback-spring.xml`).
- Rate-limiting to be added in ADR-007 before production rollout.

---

## Test Strategy

| Test | Class | Type | Scope |
|------|-------|------|-------|
| Service unit test | `VerifyIdentityServiceTest` | JUnit 5, no Spring | application/service |
| Controller integration test | `IdentityControllerTest` | @SpringBootTest RANDOM_PORT + @MockBean | full HTTP stack |

The controller test uses `@MockBean IdentityVerification` — this avoids activating the
`dev` profile (which would override the H2 test database with PostgreSQL).

---

## Rejected Alternatives

### Alt 1 — Place controller in `infrastructure/adapter/incoming/`
Rejected: violates ArchUnit `restController_onlyInWeb` rule. Build would fail at `mvn verify`.

### Alt 2 — Inject AuditLogger into VerifyIdentityService
Rejected: `AuditLogger` is in `infrastructure.logging`. The ArchUnit rule
`application_doesNotDependOnInfrastructure` would fail. Audit logging moved to the controller.

### Alt 3 — Create a new stub IdentityVerification adapter for tests
Rejected: `MockIdentityVerificationAdapter` already exists and covers 6 scenarios.
For integration tests, `@MockBean` is simpler and avoids profile activation complexity.

---

## Consequences

**Positive:**
- Identity verification is accessible to external consumers without coupling them to the full onboarding flow.
- Reuses all existing validation, mocking, and audit infrastructure.
- Clean hexagonal architecture maintained — zero ArchUnit violations.

**Negative:**
- Endpoint is initially unauthenticated (accepted as a short-term trade-off, tracked in ADR-007).
- Adds a synchronous HTTP dependency for consumers (asynchronous alternative tracked in ONBOARD-450).

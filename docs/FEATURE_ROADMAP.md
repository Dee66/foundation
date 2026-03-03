# Customer Onboarding — Feature Roadmap

Last updated: 2025-01-15  
Team: Backend Platform  
Project: customer-onboarding Spring Boot service

---

## Immediate (Sprint 47-48)

### ✅ ONBOARD-412 — Expose Identity Verification HTTP Endpoint

**Status:** In progress  
**ADR:** [ADR-006](./adr/ADR_006_IDENTITY_VERIFICATION_ENDPOINT.md)  
**Priority:** High — unblocks mobile BFF team

Expose `POST /api/v1/identity/verify` to allow external consumers to trigger SA ID
number verification on demand. Reuses existing `IdentityVerification` outbound port,
`MockIdentityVerificationAdapter`, and `SaIdNumber` validator.

Implementation steps:
1. `VerifyIdentityCommand` + `VerifyIdentityResponse` records (port/in)
2. `VerifyIdentity` inbound port interface
3. `VerifyIdentityService` (@Service)
4. `IdentityController` in `infrastructure/web/` with `@ApiVersion(1)`
5. Permit `/api/v1/identity/verify` in `WebSecurityConfig`
6. Unit tests: `VerifyIdentityServiceTest`
7. Integration tests: `IdentityControllerTest` (@SpringBootTest + @MockBean)

**Test SA IDs:**  
- `8001015009087` → VERIFIED (Luhn-valid, last-4 = 9087)  
- `8001015000087` → NOT_FOUND (last-4 = 0087 triggers NOT_FOUND mock route — wait, 0087 ≠ 0000)  
- Use ID ending `0000` for NOT_FOUND: need a valid Luhn ID ending 0000

---

### ONBOARD-418 — Customer Registration Endpoint

**Status:** Backlog  
**Priority:** High  
**Description:**  
Implement `POST /api/v1/customers` to register a new customer. Requires:
- `Customer` domain model in `domain/model/`
- `RegisterCustomer` inbound port + `RegisterCustomerCommand`
- `CustomerRepository` outbound port
- JPA adapter in `infrastructure/adapter/persistence/`
- Flyway migration for `customers` table
- Input validation: name, email, SA ID number

---

## Near-term (Sprint 49-51)

### ONBOARD-420 — Document Upload Support

**Status:** Backlog  
**Priority:** Medium  
**Description:**  
Allow customers to upload supporting documents (ID copy, proof of address) to S3.
- `DocumentUpload` domain model
- S3 outbound port + `AwsS3DocumentUploadAdapter`
- Virus scanning hook via SNS notification
- Max 10MB per file, PDF + JPEG only

### ONBOARD-425 — Rate Limiting for Identity Verification

**Status:** Backlog  
**Priority:** Medium  
**ADR:** ADR-007 (to be written — referenced in ADR-006)  
**Description:**  
Add per-IP rate limiting (20 req/min) to `/api/v1/identity/verify` before production
release. Spring Cloud Gateway or Bucket4J to be evaluated.

### ONBOARD-430 — Real eKYC Provider Integration

**Status:** Backlog  
**Priority:** High (blocks production)  
**Description:**  
Replace `MockIdentityVerificationAdapter` with a live Home Affairs eKYC provider.
Research notes: [RESEARCH_FACIAL_RECOGNITION_EKYC.md](./RESEARCH_FACIAL_RECOGNITION_EKYC.md)  
Candidate providers: Home Affairs DHA-HANIS, Smile ID, SmartSelfie.

---

## Long-term (Q3 2025)

### ONBOARD-440 — Async Verification via SQS

**Status:** Research  
**ADR:** ADR-004 (synchronous vs asynchronous — recommends starting synchronous)  
**Description:**  
Introduce asynchronous identity verification flow: POST to `/api/v1/identity/verify/async`
returns a `202 Accepted` with a job ID, result retrieved via `GET /api/v1/identity/results/{jobId}`.
SQS + SNS integration via existing `AwsConfig`.

### ONBOARD-450 — Multi-Bureau Credit Check

**Status:** Research  
**Description:**  
Integrate with credit bureau API (TransUnion / Experian) as a second outbound port
`CreditCheck`, parallel to `IdentityVerification`. Requires new domain model `CreditScore`.

---

## Completed

*(No features completed yet — service is greenfield)*

---

## Architecture Reference

- Hexagonal architecture ADRs: [docs/adr/](./adr/)
- ArchUnit rules enforced at build time — see [ARCHITECTURE.md](./ARCHITECTURE.md)
- Security model: deny-by-default, every new endpoint must be explicitly permitted in `WebSecurityConfig`
- All changes require JaCoCo 90% line coverage at `mvn verify`

# Backend Scaffolding Implementation Checklist

## 📊 Implementation Progress

<table>
<tr><td colspan="3">
<h3>🏗️ Overall Progress: <b>497 / 2037</b> tasks &nbsp;&nbsp; <b>24.4%</b></h3>
</td></tr>
<tr><td colspan="3">
<div style="background:#1e293b;border-radius:12px;padding:3px;margin:8px 0;">
<div style="background:linear-gradient(90deg,#0ea5e9,#38bdf8);width:24.4%;height:28px;border-radius:10px;text-align:center;color:#fff;font-weight:bold;font-size:13px;line-height:28px;min-width:48px;">24.4%</div>
</div>
</td></tr>
<tr>
<th align="left">Phase</th>
<th align="left">Progress</th>
<th align="left">Status</th>
</tr>
<tr>
<td><b>0.1</b> Essential Foundation</td>
<td><div style="background:#e2e8f0;border-radius:8px;width:200px;"><div style="background:#22c55e;height:18px;border-radius:8px;width:96%;text-align:center;color:#fff;font-size:11px;line-height:18px;">96%</div></div> 43/45</td>
<td>✅ Complete</td>
</tr>
<tr>
<td><b>0.2</b> Documentation & Process</td>
<td><div style="background:#e2e8f0;border-radius:8px;width:200px;"><div style="background:#22c55e;height:18px;border-radius:8px;width:100%;text-align:center;color:#fff;font-size:11px;line-height:18px;">100%</div></div> 33/33</td>
<td>✅ Complete</td>
</tr>
<tr>
<td><b>0.3</b> Banking-Grade Standards</td>
<td><div style="background:#e2e8f0;border-radius:8px;width:200px;"><div style="background:#f59e0b;height:18px;border-radius:8px;width:58%;text-align:center;color:#fff;font-size:11px;line-height:18px;">58%</div></div> 59/101</td>
<td>🟡 In Progress (42 items remain)</td>
</tr>
<tr>
<td><b>0.5</b> Bounded Context Planning</td>
<td><div style="background:#e2e8f0;border-radius:8px;width:200px;"><div style="background:#94a3b8;height:18px;border-radius:8px;width:2%;min-width:4px;"></div></div> 0/45</td>
<td>🔴 POST-REQ</td>
</tr>
<tr>
<td><b>1–20</b> Core Implementation</td>
<td><div style="background:#e2e8f0;border-radius:8px;width:200px;"><div style="background:#f59e0b;height:18px;border-radius:8px;width:19%;text-align:center;color:#fff;font-size:11px;line-height:18px;min-width:4px;">19%</div></div> 338/1813</td>
</tr>
</table>

<details>
<summary><b>📈 Detailed Progress Breakdown</b></summary>

| Metric | Value | Status |
|--------|-------|--------|
| **Total Phase Tasks** | 2037 | 📋 Complete Roadmap |
| **Completed** | 473 | ✅ Foundation Built |
| **Remaining** | 1564 | 🔄 Infrastructure & Domain Work |
| **Phase 0.1 (Essential)** | 43/45 | ✅ ~96% |
| **Phase 0.2 (Documentation)** | 33/33 | ✅ 100% |
| **Phase 0.3 (Banking Standards)** | 59/101 | 🟡 58% |
| **Phase 0.5 (Bounded Contexts)** | 0/45 | 🔴 POST-REQ |
| **Phases 1–20 (Implementation)** | 338/1813 | 🟡 Infra started |
| **TIER 1 (Certainties)** | ~236 | 🎯 Foundation + recognized work |
| **TIER 2 (ADR Decisions)** | 5 ADRs | 📋 Documented, Waiting Day 1 |
| **TIER 3 (Post-Req)** | ~1564 | ⏳ After Day 1 Requirements |

</details>

**Last Updated:** 2026-02-11 SAST (Checklist audit — corrected items, added templateability markers, YAGNI warnings)

---

## Overview
This checklist provides a comprehensive, granular breakdown of tasks to build production-ready scaffolding for a customer onboarding system at Acmebank Bank. The scaffolding focuses on infrastructure, patterns, and frameworks - NOT business logic (which will emerge during requirements gathering).

**🚀 QUICK START:** Jump to [Phase 0.1: Essential Foundation](#phase-01-essential-foundation-do-first--pre-req)

**Context:**
- Team: 4 developers (2 intermediate, 2 senior)
- Timeline: 6 months total
- Tech: Java 21, Spring Boot 3.4.2, PostgreSQL, AWS
- Requirements: Photo verification, FICA/POPIA compliance, web + mobile clients
- Key Problem: Current system accepts invalid photos (fridges!) - validation is critical

**Known from Meet & Greet (2026-02-11):**
- 📱 **Mobile app** (React.js or React Native — not our responsibility but must design API for easy integration)
- 🏦 **CIF (Customer Information File)** — core banking master record. Must integrate to create/lookup CIF entries.
- 🏛️ **DHA (Department of Home Affairs)** — government identity verification API. **Notoriously unreliable.** Team explicitly confirmed SNS→SQS pattern for resilience.
- 💼 **Acmebank Business Banking** is the primary consumer, BUT other Acmebank divisions (personal banking etc.) are interested in reusing this onboarding process company-wide.
- 🔗 **Internal APIs** (consumed by other Acmebank systems) + **External APIs** (consumed by mobile app) — confirmed dual-audience API design.

**Architectural signals from meeting:**
- ✅ SNS→SQS confirmed for DHA integration (unreliable external API → async with retry)
- ✅ At least hybrid sync/async architecture (ADR-004 partially answered)
- ✅ API must be mobile-friendly (stateless, JSON, well-documented via OpenAPI)
- ✅ System must be multi-consumer ready (not hardcoded to business banking division)
- ✅ Two distinct external system integrations: DHA (government) + CIF (core banking)
- ⚠️ Resilience patterns are now a CONFIRMED need (circuit breaker, retry, fallback for DHA)

**Scaffolding Principles:**
- ✅ Infrastructure, patterns, frameworks
- ✅ Abstractions for uncertain tech choices
- ✅ Compliance hooks (FICA/POPIA)
- ✅ Natural code style (not AI-generated)
- ❌ Business logic (too early)
- ❌ Over-engineering (YAGNI)

**DDD Focus:**
- ✅ Bounded context structure
- ✅ Aggregate patterns (not specific aggregates)
- ✅ Value object patterns (not specific value objects)
- ✅ Domain event infrastructure (not specific events)
- ✅ Repository patterns (not specific queries)
- ✅ Anti-corruption layer patterns
- ❌ Concrete domain models (emerge from requirements)
- ❌ Business rules (emerge from requirements)



## Implementation Roadmap

### Strategy: Enable Decisions, Don't Make Them

**Problem**: We can't design the solution before understanding the problem.

**Approach**: Build infrastructure that works regardless of complexity, document architectural options, implement business logic after Day 1.

---

### TIER 1: Certainties (Implement NOW)

**Core infrastructure that works for any complexity level:**

| Component | Why Certain | Phase |
|-----------|-------------|-------|
| **Maven + Spring Boot setup** | Must have working project first | 0.1 |
| **PostgreSQL + HikariCP** | Every app needs database | 0.1, 2 |
| **Flyway setup** | Need schema versioning | 0.1, 2 |
| **S3 abstraction** | Photo storage confirmed requirement | 6 |
| **Rekognition abstraction** | Photo validation is THE problem to solve | 7 |
| **DHA integration (async)** | Government ID verification, confirmed unreliable → SNS/SQS | 8a |
| **CIF integration port** | Core banking master record — confirmed requirement | 8b |
| **SNS/SQS messaging infra** | Explicitly confirmed in meet & greet for DHA resilience | 10 |
| **Resilience4j (circuit breaker)** | DHA unreliability is a confirmed constraint | 7, 8a |
| **Audit logging infra** | FICA/POPIA compliance is law, not optional | 12 (partial) |
| **Structured logging** | Need observability in production | 13 |
| **Health checks + metrics** | Need production monitoring | 0.1, 13 |
| **OpenAPI/SpringDoc** | Mobile team needs API docs, dual-audience API | 9 |
| **Docker Compose** | Need fast local iteration | 15 |
| **Testcontainers** | Need integration test capability | 0.1, 14 |
| **CI/CD skeleton** | Need to ship early and often | 17 |

**Estimated: ~250-300 tasks**

---

### ❌ TIER 2: Architectural Decisions

**Create ADRs with trade-offs, defer implementation until requirements inform the choice:**

**ADR-001: Module Structure**
- ❌ Option A: Monolith (single module)  Fast iteration, refactor later if needed
- ❌ Option B: Multi-module (4 per context)  Clear boundaries, upfront complexity
- ❌ **Decision Point**: After bounded context workshop (Phase 0.5)
- ❌ **Question for Day 1**: How many distinct business capabilities? Does language change between areas?

**ADR-002: Error Handling Strategy**
- ❌ Option A: Exceptions + @ControllerAdvice  Standard Spring, team familiar
- ❌ Option B: Result<T> pattern  Explicit errors, Railway-oriented programming
- ❌ **Decision Point**: After seeing business rule complexity
- ❌ **Question for Day 1**: How many business rule validations? Are errors part of normal flow?

**ADR-003: Domain Model Approach**
- ❌ Option A: Anemic model + service layer  Simple CRUD, easier testing
- ❌ Option B: Rich domain model (DDD)  Complex business logic, encapsulation
- ❌ **Decision Point**: After understanding business rule complexity
- ❌ **Question for Day 1**: Walk through onboarding step-by-step. How complex are the rules?

**ADR-004: Synchronous vs Asynchronous** — ⚡ PARTIALLY ANSWERED
- ❌ Option A: Synchronous REST  Simpler, easier debugging, lower volume
- ❌ Option B: Event-driven (SNS/SQS)  Decoupled, scales better, more complexity
- ✅ **Option C: Hybrid (REST for client-facing + SNS→SQS for unreliable externals)** — STRONG SIGNAL from meet & greet
- ✅ **Known**: DHA is unreliable → SNS→SQS confirmed. CIF may also benefit.
- ❌ **Remaining for Day 1**: Scope of async — DHA only? All external systems? Internal events too?
- ❌ **Question for Day 1**: Beyond DHA, which other integrations need async? Do other Acmebank divisions need to subscribe to onboarding events?

**ADR-005: Authentication Strategy** — ⚠️ mobile app context adds weight
- ❌ Option A: JWT tokens  Self-contained, stateless — **strong fit for mobile app**
- ❌ Option B: Session-based  Server-side state, simpler invalidation
- ❌ Option C: Integrate with Acmebank IDP  Existing SSO/LDAP — **likely for internal API consumers**
- ❌ **Decision Point**: Day 1 requirements
- ❌ **Question for Day 1**: Existing IDP? JWT for mobile + IDP for internal? Different auth per audience?

**Phase Mapping**: These decisions unlock Phases 1, 3, 4, 5, 10 implementation

**Estimated: 5 ADRs, ~20 tasks (documentation only)**

---

### TIER 3: Wait for Requirements

**Cannot design without domain knowledge:**

| What | Why Wait | Phase |
|------|----------|-------|
| **API contracts** | Don't know data model or use cases | 0, 9 |
| **Controllers/endpoints** | Don't know operations or flows | 9 |
| **Domain model** | Don't know entities, aggregates, rules | 3 |
| **Database schema** | Don't know entities or relationships | 2 |
| **Workflows** | Don't know process steps | 11 |
| **Security roles** | Don't know user types or permissions | 5 |
| **DHA API contract** | Know it exists + is unreliable, don't know request/response shape | 8a |
| **CIF API contract** | Know it exists, don't know protocol (REST/SOAP) or schema | 8b |
| **Internal API consumers** | Know other Acmebank divisions want to use it, don't know their needs | 9 |

**Estimated: ~900-1000 tasks**

---

### Starting Point: Phase 0.1

**Day -2 (Today):** Complete Phase 0.1 Essential Foundation to get a working Spring Boot app (2-3 hours)

**Why Phase 0.1 First?**
- Builds confidence with immediate feedback (green build, working app)
- Unblocks parallel work (others can do Phase 0.2 documentation)
- Establishes foundation for all future phases
- Tests your development environment setup

---

**Status:**
- ✅ Completed: 473 tasks
- 🔄 Remaining: 1564 tasks
- 📈 Progress: 23.2%

**Last Updated:** 2026-02-11 SAST (Checklist audit — corrected 65 items that were done but not recognized)

**Progress Scripts:**
- Windows PowerShell: `./update-progress.ps1`
- Unix/Linux/Mac: `./update-progress.sh`

---

## Phase 0.1: Essential Foundation  🟢 PRE-REQ
**Goal: Working Spring Boot application**

### Maven Project Initialization
**Estimated time: 10 minutes**

**Note**: Maven recommended for banking - enterprise standard, audit-friendly, team onboarding easier

- ✅ Initialize Maven project: `mvn archetype:generate -DgroupId=com.acmebank.onboarding -DartifactId=customer-onboarding -DarchetypeArtifactId=maven-archetype-quickstart -DarchetypeVersion=1.4 -DinteractiveMode=false`
- ✅ **NOTE**: Verify package naming with team on Day 1 (might be za.co.acmebank or com.acmebankbank instead of com.acmebank.onboarding)

### POM Configuration

- ✅ Configure pom.xml parent and properties:
  - ✅ Java 21 source/target (`<maven.compiler.source>21</maven.compiler.source>`)
  - ✅ UTF-8 encoding (`<project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>`)
  - ✅ Spring Boot 3.4.2 parent: `<parent><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-parent</artifactId><version>3.4.2</version></parent>`
- ✅ Add 12 essential dependencies:
  - ✅ spring-boot-starter-web (REST APIs)
  - ✅ spring-boot-starter-data-jpa (includes HikariCP - 10-100x performance vs new connections)
  - ✅ spring-boot-starter-actuator (health checks, metrics)
  - ✅ spring-boot-starter-validation (Jakarta Validation 3.0)
  - ✅ postgresql (org.postgresql:postgresql driver, runtime scope)
  - ✅ flyway-core + flyway-database-postgresql (database migrations)
  - ~~✅ lombok (optional)~~ → **Removed** (manual LoggerFactory preferred over annotation processing)
  - ~~✅ commons-lang3 (utility functions)~~ → **Removed** (no usage — YAGNI)
  - ✅ spring-boot-starter-test (test scope)
  - ✅ h2 (test scope - in-memory test database)
  - ✅ testcontainers-postgresql (test scope - integration testing)
  - ✅ testcontainers junit-jupiter (test scope)
- ✅ Add 9 Maven plugins:
  - ✅ spring-boot-maven-plugin (creates executable JAR)
  - ✅ maven-compiler-plugin (Java 21, -parameters flag)
  - ✅ maven-surefire-plugin (unit tests)
  - ✅ maven-failsafe-plugin (integration tests)
  - ✅ jacoco-maven-plugin (code coverage, **0.50 threshold** — stepping stone to 0.80 target)
  - ✅ maven-enforcer-plugin (Java [21,22), Maven 3.8+, ban duplicates, release deps)
  - ✅ spotless-maven-plugin (import cleanup, whitespace formatting)
  - ✅ spotbugs-maven-plugin (static analysis, Max effort, Low threshold)
  - ✅ maven-pmd-plugin (PMD 7.8.0, bestpractices + errorprone rulesets)

### Application Profiles

- ✅ Create 4 application profile files:
  - ✅ application.yml (defaults: server.port=8080, spring.application.name=customer-onboarding)
  - ✅ application-dev.yml (local PostgreSQL, debug logging)
  - ✅ application-staging.yml (AWS RDS, info logging)
  - ✅ application-prod.yml (AWS RDS multi-AZ, warn logging, HikariCP max pool size: recommend 100)

### Project Structure

- ✅ Create directory structure:
  - ✅ src/main/java/com/acmebank/onboarding/
  - ✅ src/main/resources/
  - ✅ src/test/java/com/acmebank/onboarding/
  - ✅ src/test/resources/
- ✅ Create .gitignore (target/, *.class, *.jar, *.log, .DS_Store, .idea/, .vscode/, *.iml)
- ✅ Create CustomerOnboardingApplication.java with @SpringBootApplication annotation

### Verification (CRITICAL)

- ✅ Run build: `mvn clean verify` - BUILD SUCCESS with H2 in-memory test database
- ✅ Integration test: @SpringBootTest verifies Spring context loads with all beans
- ❌ Test health endpoint: `curl http://localhost:8080/actuator/health` (should return {"status":"UP"})
- ❌ Stop application: Ctrl+C

**🎉 SUCCESS CRITERIA:** Green build + working app + health check passes = Phase 0.1 complete!

---

## Phase 0.2: Documentation & Process 🟢 PRE-REQ
**Goal: Team collaboration infrastructure**

**Priority: MEDIUM**

### Git Workflow & Standards
- ✅ Choose branching strategy (trunk-based with feature flags documented in CONTRIBUTING.md)
- ✅ Document branching strategy in CONTRIBUTING.md
- ✅ Create PR template (.github/pull_request_template.md)
- ✅ Define commit message convention (conventional commits in CONTRIBUTING.md)
- ✅ Set up commit linting
- ✅ Define code review checklist (in CONTRIBUTING.md and PR template)
- ✅ Establish review turnaround time SLA (24 hours documented in CONTRIBUTING.md)

### Architecture Decision Record (ADR) Setup
- ✅ Create docs/adr/ directory
- ✅ Create ADR template (number, title, status, context, decision, consequences)
- ✅ Document ADR process in CONTRIBUTING.md
- ✅ Create ADR-001: Module Structure (monolith vs multi-module, deferred to Day 1)
- ✅ Create ADR-002: Error Handling Strategy (exceptions vs Result<T>, deferred to Day 1)
- ✅ Create ADR-003: Domain Model Approach (anemic vs rich DDD, deferred to Day 1)
- ✅ Create ADR-004: Synchronous vs Asynchronous (REST vs events, deferred to Day 1)
- ✅ Create ADR-005: Authentication Strategy (JWT vs sessions vs IDP, deferred to Day 1)

### Development Standards
- ✅ Document Java code style (Google Java Style in CODING_STANDARDS.md)
- ✅ Set up code formatter (Spotless in pom.xml — google-java-format disabled pending Java 21 compatibility, using import cleanup + whitespace rules)
- ✅ Set up static analysis (SpotBugs + PMD plugins in pom.xml)
- ✅ Define naming conventions (documented in CODING_STANDARDS.md)
- ✅ Create coding standards document (CODING_STANDARDS.md with comprehensive guidelines)
- ✅ Document package structure conventions (in CODING_STANDARDS.md)
- ✅ Set up pre-commit hooks

### Quality Gates
- ✅ Define minimum code coverage threshold (80% documented in CODING_STANDARDS.md, JaCoCo at 0% initially)
- ✅ Define cyclomatic complexity limit (15 per method documented in CODING_STANDARDS.md)
- ✅ Define maximum class size (300 lines documented in CODING_STANDARDS.md)
- ✅ Define maximum method size (50 lines documented in CODING_STANDARDS.md)
- ✅ Set up quality gate enforcement in CI

### Documentation Structure
- ✅ Create README.md with project overview (comprehensive documentation exists)
- ✅ Create ARCHITECTURE.md with C4 model diagrams (context and container levels)
- ✅ Create docs/ directory structure (docs/adr/, docs/security/ will be added in Phase 0.3)
- ✅ Set up ADR directory and template (docs/adr/ with README, template, 5 ADRs)
- ✅ Create CONTRIBUTING.md for developers
- ✅ Create CHANGELOG.md structure and policy (Keep a Changelog format, semantic versioning)

---

## Phase 0.3: Banking-Grade Standards 🟢 PRE-REQ
**Goal: Compliance and security documentation**

**Priority: LOW**

### Banking Security Standards
- ✅ Create OWASP Top 10 mitigation checklist in `docs/security/owasp-top-10-mitigation.md`:
  - ✅ A01:2021 - Broken Access Control (implement RBAC, permission checks)
  - ✅ A02:2021 - Cryptographic Failures (TLS 1.3+, AES-256, bcrypt for passwords)
  - ✅ A03:2021 - Injection (parameterized queries, input validation)
  - ✅ A04:2021 - Insecure Design (threat modeling, secure-by-default)
  - ✅ A05:2021 - Security Misconfiguration (hardened configs, no defaults)
  - ✅ A06:2021 - Vulnerable Components (Dependabot, CVE blocking)
  - ✅ A07:2021 - Identification and Authentication Failures (MFA, session management)
  - ✅ A08:2021 - Software and Data Integrity Failures (signed artifacts, supply chain security)
  - ✅ A09:2021 - Security Logging and Monitoring Failures (audit logs, alerting)
  - ✅ A10:2021 - Server-Side Request Forgery (SSRF) (allowlist, no user-controlled URLs)
- ✅ Create security testing schedule in `docs/security/testing-schedule.md`:
  - ✅ Quarterly penetration testing (external vendor)
  - ✅ Monthly automated vulnerability scanning (OWASP ZAP, Snyk)
  - ✅ Weekly dependency security audits (Dependabot PRs)
  - ✅ Daily SAST scans (SonarQube or similar)
- ✅ Create incident response procedures in `docs/security/incident-response.md`:
  - ✅ Incident classification (CRITICAL/HIGH/MEDIUM/LOW)
  - ✅ Response time SLAs (CRITICAL: 1h, HIGH: 4h, MEDIUM: 24h, LOW: 7d)
  - ✅ Escalation chain (developer → team lead → security team → CISO)
  - ✅ Communication templates (internal, customer-facing, regulatory)
- ✅ Create security code review checklist in `docs/security/code-review-checklist.md` (validate inputs, no secrets, parameterized queries, least privilege)
- ✅ Document CVE response policy in `docs/security/cve-response-policy.md` (CRITICAL within 24h, HIGH within 7d, MEDIUM within 30d).

### Input Validation Framework
- ✅ Jakarta Validation 3.0 (included in spring-boot-starter-validation)
- ✅ Custom validator annotations (format checks only):
  - ✅ @SaIdNumber (13 digits)
  - ✅ @SaPhoneNumber (basic format)
  - ✅ @Base64Image (decode check)
  - ✅ @DocumentReference (UUID format)
- ✅ ValidationMessages.properties
- ✅ Validation groups (CreateGroup, UpdateGroup, ConsentGroup)
- ✅ ConstraintViolationException handler (@ControllerAdvice - ApiExceptionHandler)
- ✅ All validators tested

### Data Classification Framework
- ❌ ~~PiiClassification enum~~ — REMOVED (dead code, PiiMaskingConverter handles masking via regex patterns)
- ❌ ~~@PiiField annotation~~ — REMOVED (dead code, no fields annotated, not needed until domain model)
- ✅ Document data retention policies in `docs/compliance/data-retention.md` (7 years for FICA compliance)
- ✅ Document data encryption requirements in `docs/security/encryption-requirements.md` (at-rest AES-256, in-transit TLS 1.3+)
- ❌ **NOTE**: PII field annotations will be reconsidered AFTER Day 1 when domain model is known

### API Versioning Strategy
- ✅ Document API versioning approach in ADR-006: URI-based versioning (/api/v1/, /api/v2/)
- ✅ Create @ApiVersion annotation for controller methods
- ✅ Configure request mapping to include version prefix
- ✅ Document version support policy in `docs/api/versioning-policy.md`: Support N and N-1 versions, deprecation period 6 months
- ❌ **NOTE**: Implement actual API versioning AFTER Day 1 when API contracts are designed

### Dependency Governance
- ✅ Configure Maven dependencyManagement section (Testcontainers BOM)
- ✅ Add Dependabot configuration (.github/dependabot.yml):
  - ✅ Check Maven dependencies weekly
  - ✅ Auto-merge patch updates (via config)
  - ✅ Create PRs for minor/major updates
  - ✅ Security updates: create PR immediately
- ✅ Configure Maven Enforcer Plugin:
  - ✅ Require Java 21 (enforces [21,22) range)
  - ✅ Require Maven 3.8+
  - ✅ Ban duplicate dependency versions
  - ✅ Require upper-bound dependencies
  - ✅ Require release versions (no SNAPSHOTs in prod)
- ✅ Document dependency update policy in `docs/development/dependency-policy.md`:
  - ✅ Security vulnerability SLA: CRITICAL 24h / HIGH 7d / MEDIUM 30d
  - ✅ Test all updates in dev before staging
  - ✅ Full regression testing for major version updates
- ✅ Set up dependency license checking

### Certificate & Secrets Management
- ✅ Document certificate lifecycle in `docs/security/certificate-management.md`:
  - ✅ SSL/TLS certificates valid for 1 year (renew 30 days before expiry)
  - ✅ Certificate monitoring (alert 14 days before expiry)
  - ✅ Certificate rotation procedure (zero-downtime)
- ✅ Document key rotation policy in `docs/security/key-rotation.md`:
  - ✅ JWT signing keys: rotate every 90 days
  - ✅ Database passwords: rotate every 90 days (AWS Secrets Manager auto-rotation)
  - ✅ Encryption keys: rotate annually (AWS KMS auto-rotation)
  - ✅ Emergency rotation procedure (if compromise suspected)
- ✅ Configure AWS Secrets Manager integration:
  - ✅ Create AwsSecretsClient interface in application module
  - ✅ Create AwsSecretsManagerAdapter implementation in infrastructure module
  - ✅ Configure automatic secret retrieval on app startup
  - ✅ Implement secret caching (refresh every 10 minutes)
  - ✅ Add secret rotation validation tests
- ✅ Create pre-commit hook to detect secrets in code
- ✅ Document secret naming convention: `{environment}/{service}/{secret-name}`
- ✅ **WARNING**: NEVER commit secrets to Git (not even test secrets - use Testcontainers instead)

### Change Management
- ✅ Document deployment windows in `docs/operations/deployment-windows.md`:
  - ✅ Recommended: Tuesday/Thursday 10:00-14:00 SAST (confirm with Acmebank operations team)
  - ✅ Blackout periods: Friday, Monday, public holidays, month-end
  - ✅ Emergency deployment: requires CAB approval + C-level signoff
- ✅ Create rollback procedure in `docs/operations/rollback-procedure.md`:
  - ✅ Target rollback time: < 5 minutes
  - ✅ Automated rollback triggers (error rate > 1%, latency > 5s p95)
  - ✅ Database migration rollback (manual SQL scripts)
- ✅ Create Change Advisory Board (CAB) approval template in `docs/operations/cab-approval-template.md`:
  - ✅ Change type (emergency/standard/minor)
  - ✅ Business impact assessment
  - ✅ Risk assessment
  - ✅ Rollback plan
  - ✅ Testing evidence
- ✅ Document deployment checklist in `docs/operations/deployment-checklist.md` (code review, tests pass, security scan, performance test, CAB approval)
- ✅ Create deployment notification templates
- ✅ Document post-deployment validation checklist (health checks, smoke tests, monitoring alerts)
- ✅ Configure deployment pipeline gates
- ❌ **NOTE**: Tune deployment windows and rollback thresholds after observing production patterns

---

## Phase 0.5: Bounded Context Planning (Strategic DDD) 🔴 POST-REQ
**Goal: Identify bounded contexts AFTER Day 1 requirements gathering**

**⚠️ CRITICAL**
**Note**: This is planning/design work, NOT code. Focus on backend domain structure only.

### Bounded Context Identification
- ❌ Schedule 2-3 hour workshop with domain experts (product, compliance, business analysts)
- ❌ Identify bounded contexts using business capabilities:
  - ❌ What are the major business capabilities? (e.g., Onboarding, Documents, Compliance)
  - ❌ Where does language change? ("Application" vs "Document" vs "Risk Assessment")
  - ❌ What changes together? (workflow steps vs audit logging)
- ❌ Document initial bounded context candidates in `docs/bounded-contexts.md`:
  - ❌ Identity & Access (authentication, authorization) - BACKEND ONLY
  - ❌ Customer Onboarding (KYC, document upload, verification) - PRIMARY CONTEXT
  - ❌ Document Management (storage, retrieval, lifecycle) - BACKEND ONLY
  - ❌ Compliance & Audit (FICA, POPIA, audit logs) - BACKEND ONLY
  - ❌ Notification (SMS, email) - BACKEND ONLY, NO UI
- ❌ Validate contexts with team (do they make sense?)

### Context Map Creation
- ❌ Create visual context map showing relationships (docs/context-map.md or Mermaid diagram)
- ❌ Define integration patterns between contexts:
  - ❌ Domain Events (preferred - loose coupling, async)
  - ❌ REST API (synchronous - use sparingly)
  - ❌ NEVER: Direct database access (breaks encapsulation)
- ❌ Document which context is upstream/downstream for each relationship
- ❌ Identify Anti-Corruption Layers (ACLs) needed for external systems (AWS, third-party APIs)

### Module Structure Per Context
- ❌ Decide on module structure: **One bounded context = 4 modules**
  ```
  onboarding-context/
    onboarding-domain/       (pure Java, NO Spring)
    onboarding-application/  (use cases, commands, queries)
    onboarding-infrastructure/ (Spring, JPA, AWS adapters)
    onboarding-boot/         (Spring Boot entry point)
  ```
- ❌ Update Phase 1 tasks to create module structure for PRIMARY context only (not all contexts yet)
- ❌ Document module dependency rules (domain → application → infrastructure → boot)
- ❌ Plan ArchUnit tests to enforce module boundaries (implement in Phase 4)

### Ubiquitous Language
- ❌ Create `docs/ubiquitous-language.md` with terms from domain experts
- ❌ Document key business terms (what do product/compliance teams call things?)
- ❌ Document synonyms to AVOID ("Application" vs "Request" - pick ONE!)
- ❌ Document domain concepts (Applicant, Customer, KYC, FICA, Risk Score, CIF, DHA verification, etc.)
- ❌ Document known terms from meet & greet: CIF (Customer Information File), DHA (Department of Home Affairs)
- ❌ Use ubiquitous language in ALL code (class names, method names, variables)
- ❌ Add to PR checklist: "Does code use ubiquitous language?"

### Anti-Corruption Layer Planning
- ❌ List all external systems that need ACLs:
  - ❌ AWS Rekognition (face/biometric verification)
  - ❌ AWS S3 (document storage)
  - ✅ **DHA — Department of Home Affairs** (government identity verification API — KNOWN unreliable, SNS→SQS confirmed)
  - ✅ **CIF — Customer Information File** (Acmebank core banking master record — protocol TBD: REST/SOAP/direct DB)
  - ❌ SMS/notification provider
  - ❌ Other Acmebank internal APIs (personal banking etc. want to consume our onboarding events)
  - ❌ [Refine after requirements]
- ❌ For each external system, plan ACL:
  - ❌ Define domain interface (port) - what does OUR domain need?
  - ❌ Plan adapter implementation - translates external model to domain model
  - ❌ Ensure domain stays pure (no AWS/DHA/CIF classes in domain module)
  - ❌ **DHA ACL**: Must handle async request/response (SNS→SQS), retries, circuit breaker, fallback to manual verification
  - ❌ **CIF ACL**: Must handle potential dual protocol (REST for new, SOAP/DB for legacy), data format translation

### Verification - Phase 0.5
- ❌ Bounded contexts identified and documented (validated with domain experts)
- ❌ Context map created and approved by team
- ❌ Module structure planned for PRIMARY context
- ❌ Ubiquitous language documented (workshop completed)
- ❌ ACL strategy documented for external systems
- ❌ Team understands strategic DDD approach
- ❌ Ready to implement Phase 1 with correct module structure

---

## Phase 1: Project Foundation [DEFERRED]
**Goal: Project structure based on ADR-001 decision**

**⚠️ WAIT**: This phase depends on ADR-001 (Module Structure) decision from workshop.

**NOTE**: Build tool setup (Maven) has been moved to Phase 0 (Java Project Initialization section)

### Module Structure (AFTER ADR-001 Decision)
**Option A: Monolith (if simple)**
- ❌ Create single module: `customer-onboarding/`
- ❌ Structure: `src/main/java/com/acmebank/onboarding/{config,storage,validation,compliance}/`

**Option B: Multi-Module (if multiple contexts)**
- ❌ Create module per bounded context (decided in Phase 0.5)
- ❌ Each context: 4 modules (domain/application/infrastructure/boot)
- ❌ Configure module dependencies (enforce boundaries)

### Essential Dependencies (Abstract - Any Structure)
- ✅ Add spring-boot-starter-web (REST APIs - universal)
- ✅ Add spring-boot-starter-data-jpa (database access - universal)
- ✅ Add spring-boot-starter-actuator (health checks, metrics - universal)
- ✅ Add spring-boot-starter-validation (Jakarta Validation 3.0 - universal)
- ✅ Add PostgreSQL driver (org.postgresql:postgresql - confirmed requirement)
- ~~❌ Add commons-lang3 (utility functions - universal)~~ → **Removed from project** (no usage)

### Conditional Dependencies (AFTER ADR Decisions)
- ❌ **IF ADR-005 = JWT**: Add spring-boot-starter-security + oauth2-resource-server
- ❌ **IF ADR-005 = Session**: Add spring-boot-starter-security + session support
- ❌ **IF ADR-002 = Result<T>**: No extra dependency (implement pattern)
- ❌ **IF caching needed**: Add spring-boot-starter-cache
- ❌ **IF complex mappings**: Add MapStruct OR write manual mappers
- ~~❌ Lombok added (optional dependency in pom.xml)~~ → **Removed from project** (manual LoggerFactory preferred)

### Confirmed Dependencies (from Meet & Greet signals)
- ✅ **Resilience4j** (resilience4j-spring-boot3) — CONFIRMED: DHA unreliable → circuit breaker, retry, bulkhead
- ✅ **AWS SDK SQS + SNS** — CONFIRMED: SNS→SQS pattern explicitly mentioned for DHA
- ✅ **SpringDoc OpenAPI** (springdoc-openapi-starter-webmvc-ui) — CONFIRMED: mobile team needs API docs

### Configuration Structure
- ✅ Create src/main/resources/application.yml (defaults)
- ✅ Create application-dev.yml (local PostgreSQL, Localstack, debug logging)
- ✅ Create application-staging.yml (AWS RDS, real services, info logging)
- ✅ Create application-prod.yml (AWS RDS multi-AZ, warn logging)
- ~~❌ Create bootstrap.yml for config loading order~~ → **N/A** (only needed for Spring Cloud Config, not in use)
- ✅ Set up profile activation via environment variable (SPRING_PROFILES_ACTIVE)
- ✅ Create @ConfigurationProperties class for application settings (AwsProperties record exists — add more as needed)
- ❌ Add @Validated to configuration classes
- ❌ Create ConfigLoader utility for programmatic config access
- ✅ Document configuration properties in application.yml comments

### Environment-Specific Settings
- ✅ Define database connection settings per environment
- ❌ Define thread pool sizing per environment
- ❌ Define timeout values per environment (connect, read, write)
- ❌ Define retry policies per environment
- ❌ Define external service endpoints per environment
- ❌ Define feature flags per environment
- ✅ Define logging levels per environment
- ❌ Define cache TTL per environment

### Verification - Phase 1
- ✅ `./mvnw clean install` OR `./gradlew build` succeeds
- ❌ Application starts successfully with dev profile
- ❌ Application starts successfully with staging profile (mock externals)
- ❌ Application starts successfully with prod profile (mock externals)
- ❌ Actuator health endpoint returns UP: http://localhost:8080/actuator/health
- ❌ Actuator info endpoint returns application info
- ❌ Logs show correct profile activation
- ❌ Configuration properties load correctly in each profile

---

## Phase 2: Database & Migration Layer 🟡 HYBRID
**Goal: Database connectivity with versioned schema migrations**

**🟢 PRE-REQ**: Database setup, HikariCP, Flyway setup
**🔴 POST-REQ**: Actual migration scripts (need aggregates first!)

### Migration Tool Setup
- ✅ Choose migration tool (Flyway)
- ✅ Add Flyway dependencies (flyway-core + flyway-database-postgresql)
- ✅ Create db/migration/ directory structure
- ✅ Create V001__initial_schema.sql (baseline placeholder: `SELECT 1;`)
- ✅ Configure Flyway in application.yml (baseline-on-migrate, classpath location)
- ✅ Set up migration baseline for existing databases (baseline-on-migrate: true)
- ✅ Define migration naming convention (V###__description.sql)
- ✅ Document migration best practices (DDL only, no DML OR separate data migrations)

### Database Configuration
**Note**: HikariCP (included in spring-boot-starter-data-jpa) reuses database connections for 10-100x performance improvement vs creating new connections per request. Configuration values below are recommendations - tune after load testing.
- ✅ Configure HikariCP connection pool
  - ✅ Max pool size: 100 for staging/prod
  - ✅ Max pool size: Recommend 10 for dev (adequate for single developer)
  - ✅ Connection timeout: 30 seconds
  - ✅ Idle timeout: 10 minutes
  - ✅ Max lifetime: 30 minutes
  - ✅ Minimum idle: 10
- ✅ Configure JPA/Hibernate settings
  - ✅ Dialect: PostgreSQLDialect
  - ✅ DDL auto: validate
  - ✅ Show SQL: false (base), configurable per profile
  - ✅ Format SQL: false (base)
  - ✅ Use JDBC batch inserts: true
  - ✅ Batch size: 50
  - ❌ Second level cache: enabled (configure regions)
  - ❌ Query cache: enabled
- ❌ Configure PostgreSQL-specific features
  - ❌ Enable prepared statement caching
  - ❌ Enable SSL for staging/prod (sslmode=require)
  - ❌ Set search_path if using schemas
- ❌ Configure database read replicas (for reads - staging/prod only)
- ❌ Create database initialization script (for local Dev only)

### Database Security (Banking-Grade)
- ❌ Configure SSL/TLS connections to PostgreSQL (sslmode=require for staging/prod, disable-ssl-host-verification for dev)
- ❌ Create dedicated read-only database user for reporting/analytics queries (prevent accidental writes)
- ❌ Configure RDS encryption at rest (AWS KMS, AES-256)
- ❌ Configure automated backups:
  - ❌ Retention period: Recommend 30 days (tune based on compliance requirements)
  - ❌ Backup window: Recommend during low-traffic hours (tune based on usage patterns)
  - ❌ Point-in-time recovery enabled
- ❌ Configure multi-AZ deployment for production (automatic failover < 2 minutes)
- ❌ Enable RDS Performance Insights (monitor slow queries, identify bottlenecks)
- ❌ Enable Enhanced Monitoring (OS-level metrics: CPU, memory, I/O)
- ❌ Configure deletion protection (prevent accidental database deletion)
- ❌ Configure database access via bastion host OR VPN only (no public internet access)
- ✅ Document database access request procedure in `docs/development/database-access.md` (approval required, temporary credentials only)
- ❌ **NOTE**: Tune backup retention and multi-AZ settings after confirming compliance and budget requirements

### Base Entity Infrastructure
- ✅ Create BaseEntity abstract class in domain module
  - ✅ Add id field (UUID)
  - ✅ Add version field for optimistic locking (@Version)
  - ✅ Add createdAt field (Instant, non-null)
  - ✅ Add updatedAt field (Instant, non-null)
  - ✅ Add createdBy field (String, captures user ID)
  - ✅ Add updatedBy field (String, captures user ID)
- ✅ Create AuditingEntityListener for automatic audit field population
- ✅ Configure JPA auditing (@EnableJpaAuditing)
- ✅ Create AuditorAware implementation (gets current user from SecurityContext)
- ✅ Create SoftDeletable interface (for entities that soft-delete)
  - ✅ Add deletedAt field (Instant, nullable)
  - ✅ Add deletedBy field (String, nullable)
  - ✅ Add @SQLRestriction to exclude soft-deleted by default
- ✅ Create entity equality/hashCode strategy (id-based)

### Repository Layer Foundation
- ✅ Create base Repository interface in application module (NOT extending CrudRepository)
- ❌ Define repository method naming conventions
- ✅ Create RepositoryImpl base class in infrastructure module
- ✅ **Create TestEntity ONLY for repository infrastructure validation (NOT domain-specific):**
  - ✅ id (UUID)
  - ✅ version (Long, for optimistic locking)
  - ✅ name (String, simple test data)
  - ✅ All audit fields from BaseEntity (createdAt, updatedAt, createdBy, updatedBy)
  - ❌ **NOTE**: This is INFRASTRUCTURE TESTING only - delete TestEntity when real domain entities
  - ❌ **WARNING**: DO NOT create actual domain entities (Application, Customer, Document, etc.)
- ✅ Create TestEntityRepository interface in application module
- ✅ Create JpaTestEntityRepository implementation in infrastructure module
- ✅ Add basic query methods (findById, save, findAll with pagination)
- ❌ Add pagination support for list queries

### Aggregate Design Pattern (DDD Scaffolding)
- ✅ Create @Aggregate annotation (marker for aggregate roots) — `@Aggregate` with `boundedContext` attribute
- ❌ Document 4 rules of aggregate design in `docs/adrs/aggregate-design.md`:
  ```
  1. Protect business invariants inside aggregate boundaries
  2. Design small aggregates (reference others by ID, not objects)
  3. Reference other aggregates by ID only (no object references)
  4. Update one aggregate per transaction (use domain events for multi-aggregate changes)
  ```
- ✅ Create AggregateRoot base class or interface:
  - ✅ Domain event collection (registerEvent, getEvents, clearEvents) — `AggregateRoot` extends `BaseEntity`
  - ❌ Encapsulation (no public setters, only business methods)
- ❌ Create example aggregate showing pattern (not business-specific, just structure):
  ```java
  @Aggregate
  public class ExampleAggregate {
      private ExampleId id;
      private List<ChildEntity> children = new ArrayList<>();
      private Status status;
      // Reference other aggregates by ID only!
      private OtherAggregateId relatedAggregateId;
      
      // Business methods (enforce invariants)
      public Result<Void> doSomething() {
          if (/* violates invariant */) {
              return Result.failure("Invariant violated");
          }
          this.status = Status.CHANGED;
          registerEvent(new SomethingHappenedEvent(this.id));
          return Result.success();
      }
  }
  ```
- ❌ Document when to combine vs separate aggregates (see `docs/ddd-enhancements.md`)
- ❌ Plan ArchUnit tests to enforce aggregate rules (implement in Phase  4)

### Database Migration: Initial Schema
**NOTE**: These are INFRASTRUCTURE TEST migrations only - replace with actual domain schema
- ✅ Create V002__create_test_entities_table.sql
  - ✅ All TestEntity fields (id, version, name, audit fields)
  - ✅ Primary key constraint
  - ✅ Index on: name, createdAt
- ✅ Create V003__create_audit_log_table.sql (for compliance)
  - ✅ id, tableName, recordId, action, changes, userId, timestamp, ipAddress
  - ✅ Index on: tableName + recordId, userId, timestamp
- ❌ Test migrations run successfully on empty database
- ❌ Test migrations are idempotent (can rerun without errors)
- ✅ Document rollback procedures (manual SQL scripts in migration comments)
- ❌ **WARNING**: Delete V002__create_test_entities_table.sql when creating actual domain schema

### Verification - Phase 2
- ❌ Database migrations run automatically on application startup
- ✅ TestEntity can be persisted and retrieved (infrastructure validation only)
- ✅ Audit fields (createdAt, updatedAt, createdBy) populate automatically
- ✅ Optimistic locking works (update same entity twice, second fails)
- ✅ Soft delete works (entity marked deleted, not physically removed)
- ❌ Connection pool metrics visible in actuator (/actuator/metrics/hikaricp.*)
- ❌ Can query database using JPA and native queries
- ❌ Pagination works correctly

---

## Phase 3: Virtual Threads & Async Infrastructure 🟡 HYBRID
**Goal: Enable Java 21 virtual threads for improved I/O concurrency**

**🟢 PRE-REQ Tasks**: Virtual threads setup, DDD pattern interfaces
**🔴 POST-REQ Tasks**: Actual domain model (aggregates, entities, value objects)

### Virtual Thread Configuration
- ✅ Enable virtual threads via `spring.threads.virtual.enabled: true` in application.yml (Spring Boot 3.2+ handles Tomcat integration automatically — no custom bean needed)
- ❌ Create VirtualThreadExecutor bean for @Async methods (if async processing needed)
- ❌ Enable async processing (@EnableAsync) — only if use cases require it
- ❌ Set thread name prefix for debugging ("virtual-thread-")
- ❌ Configure virtual thread monitoring (JMX OR Actuator custom endpoint)

### Structured Concurrency Utilities
- ❌ Create StructuredExecutor utility class
  - ❌ executeParallel(List<Callable<T>>) - runs all, waits for all
  - ❌ executeParallelWithTimeout(List<Callable<T>>, Duration) - with timeout
  - ❌ executeWithFailFast(List<Callable<T>>) - fails on first error
- ❌ Create CompletionHandler for result aggregation
- ❌ Add timeout configuration per use case
- ❌ Add error handling patterns (fail-fast vs collect-failures)
- ❌ Create example parallel service method (document verification + face matching)

### Connection Pool Adjustments
- ✅ HikariCP max pool size set to 100 (staging/prod) — configured in application-staging.yml and application-prod.yml
- ❌ Increase PostgreSQL max_connections if needed (coordinate with DBA)
- ❌ Test connection pool under load (can handle 1000+ concurrent requests)
- ❌ Monitor for connection pool exhaustion

### Verification - Phase 3
- ❌ Server logs show virtual threads enabled on startup
- ❌ Thread dumps show "VirtualThread" entries (jstack OR actuator/threaddump)
- ❌ Can execute 1000 concurrent requests without thread exhaustion
- ❌ Parallel operations execute correctly (test with parallel API calls)
- ❌ Timeouts work as expected
- ❌ Error handling works (one task fails, others continue OR fail-fast)
- ❌ Performance improvement visible (benchmark simple I/O operation)

---

## Phase 4: Exception Handling & Error Responses � DEFERRED
**Goal: Error handling strategy based on ADR-002 decision**

**⚠️ WAIT**: This phase depends on ADR-002 (Error Handling Strategy) decision.

### Standard Spring Exception Handling (Can Do Now - Works for Both Options)
- ✅ Create @ControllerAdvice for global exception handling
- ✅ Handle common Spring exceptions (MethodArgumentNotValidException, etc.)
- ✅ Create ErrorResponse DTO:
  ```java
  public record ErrorResponse(
      String timestamp,
      int status,
      String error,
      String message,
      String path,
      String correlationId
  ) {}
  ```
- ✅ Log all exceptions with correlation ID
- ✅ Return proper HTTP status codes (400, 404, 409, 500, etc.)
- ✅ Configure Jackson to handle error serialization

### Result Pattern (IF ADR-002 = Result<T>)
- ✅ Create Result<T> sealed interface in domain/model (Success<T> + Failure<T> records)
  - ✅ Monadic API: map(), flatMap(), orElseGet(), onSuccess(), onFailure()
  - ✅ Factory methods: success(T), failure(code, message)
  - ✅ Java 21 pattern matching compatible (switch expressions)
  - ✅ Null-safe (rejects null success value, null error code/message)
  - ✅ 17 unit tests covering all operations
- ❌ Create DomainError record — 🔴 POST-REQ (wait for ADR-002 decision)
- ❌ Document Result usage guidelines — 🔴 POST-REQ
- ❌ Update aggregates to return Result<T> — 🔴 POST-REQ
- ❌ Create ResultController base class for handling Result → HTTP mapping — 🔴 POST-REQ

### Exception Hierarchy (IF ADR-002 = Exceptions)
- ✅ Create base DomainException in domain module — abstract RuntimeException with `errorCode` field
- ✅ Create domain-specific exceptions (partial — more when spec arrives):
  - ✅ BusinessRuleViolationException (business rule violations) — maps to 422
  - ✅ EntityNotFoundException (resource not found) — maps to 404
  - ✅ DuplicateEntityException (uniqueness violations) — maps to 409 Conflict
  - ❌ InvalidStateTransitionException (workflow violations)
  - ❌ InsufficientPermissionsException (authorization failures)
- ✅ Create infrastructure exceptions in infrastructure module:
  - ✅ IntegrationException (third-party API failures) — carries `serviceName` + `retryable` flag, maps to 503
  - ✅ StorageNotFoundException + StorageQuotaExceededException (S3, file system failures)
  - ✅ DatabaseException (persistence failures) — transient flag for 503 vs 500
- ❌ Document when to use checked vs unchecked exceptions (ADR)

### Global Exception Handling
- ✅ Create @ControllerAdvice global exception handler
- ❌ Handle BusinessException → 400 Bad Request with details
- ✅ Handle EntityNotFoundException → 404 Not Found (in ApiExceptionHandler)
- ❌ Handle ValidationException → 400 Bad Request with field errors
- ❌ Handle InvalidStateTransitionException → 409 Conflict
- ❌ Handle InsufficientPermissionsException → 403 Forbidden
- ✅ Handle IntegrationException → 503 Service Unavailable (in ApiExceptionHandler)
- ✅ Handle generic Exception → 500 Internal Server Error (log stack trace, hide from client)
- ✅ Handle MethodArgumentNotValidException → 400 with validation errors
- ✅ Handle ConstraintViolationException → 400 with constraint details
- ✅ Handle AccessDeniedException → 403 Forbidden
- ✅ Handle AuthenticationException → 401 Unauthorized

### Error Response Structure
- ✅ Create ErrorResponse DTO with standard fields:
  - ✅ timestamp (ISO-8601)
  - ✅ status (HTTP status code)
  - ✅ error (HTTP status text, e.g., "Bad Request")
  - ✅ message (user-friendly message)
  - ✅ errors (list of field errors for validation)
  - ✅ path (request URI)
  - ✅ traceId (correlation ID for debugging)
- ✅ Create FieldError DTO (field, rejectedValue, message)
- ✅ Ensure errors are user-friendly (not stack traces)
- ✅ Ensure errors are actionable (tell user what to fix)
- ✅ Log errors with full context (but don't expose to client)

### Verification - Phase 4
- ❌ BusinessException returns 400 with correct structure
- ❌ EntityNotFoundException returns 404
- ✅ Validation errors return 400 with field-level details
- ✅ Unhandled exceptions return 500 without stack traces
- ✅ All error responses include traceId/correlationId
- ✅ Error messages are user-friendly and actionable
- ✅ Errors are logged with sufficient context for debugging

---

## Phase 5: Security Foundation 🟡 HYBRID
**Goal: Authentication, authorization, and security hardening**

**🟢 PRE-REQ**: JWT infrastructure, filter chains, auth abstraction
**🔴 POST-REQ**: Specific roles, permissions, business rules

### Spring Security Configuration
- ✅ Create SecurityConfig class
- ✅ Configure security filter chain
- ❌ Disable CSRF for stateless APIs (enable for session-based if needed)
- ✅ Configure CORS (allow frontend origins, credentials, headers)
- ❌ Configure session management (STATELESS for JWT)
- ✅ Configure security headers:
  - ✅ X-Content-Type-Options: nosniff
  - ✅ X-Frame-Options: DENY
  - ✅ X-XSS-Protection: 0 (modern best practice — CSP supersedes XSS filter)
  - ✅ Strict-Transport-Security: max-age=31536000 (HTTPS only)
  - ✅ Content-Security-Policy (restrictive policy)
- ❌ Configure HTTPS enforcement (redirect HTTP to HTTPS, except actuator health)
- ❌ Configure allowed HTTP methods (POST, GET, PUT, DELETE, OPTIONS)

### OAuth2 + JWT Setup
- ❌ Add oauth2-resource-server dependency
- ❌ Add JWT dependencies (io.jsonwebtoken:jjwt-api, jjwt-impl, jjwt-jackson)
- ❌ Create JwtTokenService in infrastructure module
  - ❌ generateAccessToken(User) - short-lived (15 minutes)
  - ❌ generateRefreshToken(User) - long-lived (7 days)
  - ❌ validateToken(String) - signature + expiry validation
  - ❌ extractClaims(String) - parse token
  - ❌ revokeToken(String) - blacklist token (Redis OR database)
- ❌ Configure JWT decoder (JwkSetUri OR secret key)
- ❌ Create custom JWT authentication converter (extract user, roles, permissions)
- ❌ Create JwtAuthenticationFilter (extract token from Authorization header)
- ❌ Add filter to security chain (before UsernamePasswordAuthenticationFilter)

### OAuth2 Social Login Providers
- ❌ Configure Google OAuth2 provider (client ID, secret, redirect URI)
- ❌ Configure Facebook OAuth2 provider (client ID, secret, redirect URI)
- ❌ Configure Apple Sign In provider (client ID, key, redirect URI)
- ❌ Create OAuth2UserService implementation (load user from OAuth2 profile)
- ❌ Create OAuth2SuccessHandler (generates JWT after successful OAuth2 login)
- ❌ Create OAuth2FailureHandler (handles OAuth2 errors)
- ❌ Store OAuth2 tokens securely (encrypt if persisting)
- ❌ Configure token refresh mechanism

### Permission-Based Authorization
- ❌ Define Permission enum (VIEW_APPLICATION, SUBMIT_APPLICATION, APPROVE_APPLICATION, etc.)
- ❌ Create PermissionEvaluator implementation
- ❌ Configure method security (@EnableMethodSecurity)
- ❌ Use @PreAuthorize("hasPermission('APPLICATION', 'SUBMIT')") on methods
- ❌ Create role-to-permission mapping (APPLICANT, REVIEWER, ADMIN)
- ❌ Document permission model in README

### Rate Limiting
- ❌ Add Bucket4j OR Resilience4j dependency
- ❌ Create RateLimitingFilter
  - ❌ Per user: 100 requests/minute
  - ❌ Per IP: 200 requests/minute (unauthenticated)
  - ❌ Per endpoint: document upload limited to 10/minute
- ❌ Use Redis for distributed rate limiting (Lettuce client)
- ❌ Return 429 Too Many Requests when limit exceeded
- ❌ Add Retry-After header with reset time

### Granular Rate Limiting (Per Endpoint)
- ❌ Configure rate limit categories based on endpoint sensitivity:
  - ❌ Document upload endpoints: Recommend 10 requests/minute (prevents abuse, tune based on legitimate user patterns)
  - ❌ Write operations (POST, PUT, DELETE): Recommend 20 requests/minute (balance protection vs usability)
  - ❌ Read operations (GET): Recommend 100 requests/minute (more permissive, still prevents scraping)
  - ❌ Admin/internal endpoints: Recommend 500 requests/minute (trusted users, monitor for compromise)
  - ❌ Public endpoints (health, metrics): Unlimited (monitoring must work during incidents)
- ❌ Implement RFC 6585 rate limit headers:
  - ❌ 429 Too Many Requests status code
  - ❌ Retry-After header (seconds until limit resets)
  - ❌ X-RateLimit-Limit header (total allowed per window)
  - ❌ X-RateLimit-Remaining header (requests left in current window)
  - ❌ X-RateLimit-Reset header (Unix timestamp when limit resets)
- ❌ Document rate limit policy in `docs/api/rate-limiting-policy.md` (per-endpoint limits, how to request increase)
- ❌ **NOTE**: Tune limits after observing production traffic patterns - these are starting recommendations

### Session Management
- ❌ Configure session timeout (10 minutes inactive for in-progress applications)
- ❌ Configure absolute session timeout (30 minutes)
- ❌ Configure concurrent session control (1 session per user OR unlimited)
- ❌ Configure session fixation protection (migrateSession)
- ❌ Store session metadata in Redis (user ID, login time, last activity)

### Secrets Management
- ✅ Configure AWS Secrets Manager integration (AwsSecretsManagerAdapter with ConcurrentHashMap cache, configurable TTL, stale fallback on SdkException)
- ❌ Move JWT secret to Secrets Manager (POST-REQ — needs ADR-005 authentication decision)
- ❌ Move OAuth2 client secrets to Secrets Manager (POST-REQ — needs ADR-005)
- ❌ Move database passwords to Secrets Manager (POST-REQ — production infrastructure)
- ❌ Configure automatic secret rotation (POST-REQ — production infrastructure)
- ✅ Document secret naming conventions (`{environment}/{service}/{secret-name}` in SecretsClient Javadoc)
- ✅ Never commit secrets to Git (Gitleaks in pre-commit hook + CI quality gate + .gitleaks.toml allowlist)

### Security Testing
- ❌ Test authentication required for protected endpoints
- ❌ Test JWT validation (expired token, invalid signature, missing token)
- ❌ Test OAuth2 login flow (mock OAuth2 server in tests)
- ❌ Test permission enforcement (@PreAuthorize annotations)
- ❌ Test rate limiting (exceed limit, verify 429 response)
- ✅ Test CORS (preflight requests, allowed origins)
- ✅ Test security headers (validate response headers)
- ❌ Test HTTPS enforcement (HTTP redirects to HTTPS)

### Verification - Phase 5
- ❌ Can authenticate with Google/Facebook/Apple (mock in tests)
- ❌ JWT token generated after successful authentication
- ❌ Protected endpoints return 401 when unauthenticated
- ❌ Protected endpoints return 403 when insufficient permissions
- ❌ Rate limiting works (exceeding limit returns 429)
- ✅ CORS works (OPTIONS preflight succeeds, browser requests allowed)
- ✅ Security headers present in all responses
- ❌ HTTPS enforced (HTTP requests redirect)
- ❌ Session timeout works (inactive session expires)

---

## Phase 6: Document Storage Abstraction � HYBRID
**Goal: Abstract document storage (S3, filesystem) with secure handling**

**🟢 PRE-REQ**: Port interface, storage adapter shapes, dev filesystem adapter
**🔴 POST-REQ**: File size limits, MIME restrictions, image quality thresholds (business decisions)

### Storage Port Interface
- ✅ Create DocumentStoragePort interface in application module (`DocumentStorage.java` in `application.port.out`)
  - ✅ upload(byte[] data, String contentType, Map metadata) → String storageKey
  - ✅ download(String storageKey) → byte[]
  - ✅ delete(String storageKey)
  - ✅ generatePresignedUrl(String storageKey, Duration expiry) → String
- ✅ Create DocumentReference value object (storageKey, bucket, region) — record with `generate()` factory
- ✅ Create DocumentMetadata value object (filename, contentType, size, checksum) — record with MAX_SIZE_BYTES
- ✅ Create StorageException hierarchy (StorageNotFoundException, StorageQuotaExceededException) — in `domain.exception`

### File Validation Framework 🔴 POST-REQ (size limits and MIME types are business decisions)
- ✅ Create FileValidator interface — inbound port with `ValidationResult` record
- ❌ Implement FileSizeValidator (max 10MB for documents, 5MB for photos) — 🔴 size limits need business input
- ❌ Implement FileTypeValidator (only allow: image/jpeg, image/png, application/pdf) — 🔴 allowed types need business input
- ❌ Implement MimeTypeValidator (validate actual content, not just extension) — 🔴 depends on allowed types
- ✅ Implement VirusScanner interface — outbound port with `ScanResult` record + `MockVirusScannerAdapter`
- ✅ Create FileValidationChain — composite chain-of-responsibility, fail-fast + `FileSizeValidator`, `ContentTypeValidator`, `VirusScanValidator`

### Image Quality Validation (Critical - Solves Fridge Photo Problem!) 🔴 POST-REQ (thresholds are business decisions)
- ❌ Create ImageQualityValidator
  - ❌ Minimum resolution: 1280x720 for ID documents, 640x480 for selfies
  - ❌ Maximum resolution: 4096x4096 (reject enormous files)
  - ❌ Brightness check: not too dark, not too bright (histogram analysis)
  - ❌ Blur detection: reject blurry images (Laplacian variance)
  - ❌ Face detection: selfies MUST contain faces
  - ❌ Document detection: ID documents MUST contain rectangular document
  - ❌ Glare detection: reject images with >10% glare
- ❌ Add ImageMagick OR Thumbnailator dependency for image processing
- ❌ Create image metadata extractor (resolution, format, EXIF data)
- ❌ Strip EXIF data for privacy (GPS, device info)

### S3 Storage Adapter
- ❌ Add AWS SDK S3 dependency (software.amazon.awssdk:s3)
- ❌ Create S3ClientConfig
  - ❌ Configure Cape Town region (af-south-1) for POPIA compliance
  - ❌ Configure credentials provider (IAM roles, not access keys)
  - ❌ Configure client-side encryption (KMS key)
  - ❌ Configure multipart upload threshold (5MB)
- ❌ Create S3DocumentStorageAdapter implementing DocumentStoragePort
  - ❌ Use PutObjectRequest with server-side encryption (AES-256)
  - ❌ Generate unique keys (UUID-based OR applicant-ID/document-type/timestamp)
  - ❌ Set appropriate Content-Type and metadata
  - ❌ Calculate and store MD5 checksum for integrity
  - ❌ Tag objects (environment, document-type, retention-period)
- ❌ Configure S3 bucket lifecycle policies (transition to Glacier after 1 year, delete after 5 years)
- ❌ Configure S3 bucket versioning (enabled for audit/recovery)
- ❌ Configure S3 bucket access logging
- ❌ Configure S3 bucket encryption (AES-256 OR KMS)
- ❌ Configure S3 bucket public access block (block ALL public access)

### Local Filesystem Adapter (Dev Only) — 🟢 CAN TEMPLATE NOW
- ❌ Create LocalFileStorageAdapter implementing DocumentStoragePort
- ❌ Configure storage directory (./data/documents/ in dev)
- ❌ Create directory structure on initialization
- ❌ Implement same validation as S3 adapter
- ❌ Use file locks to prevent concurrent access issues

### Storage Factory Pattern
- ❌ Create DocumentStorageFactory
- ❌ Select S3 adapter for staging/prod profiles
- ❌ Select LocalFile adapter for dev profile
- ❌ Return appropriate implementation based on configuration

### Secure Deletion Scheduling
- ❌ Create ScheduledDeletionService
- ❌ After verification completes, schedule biometric photo deletion (immediate OR 24 hours)
- ❌ Keep document references (not raw files) for audit trail
- ❌ Log all deletions to audit log
- ❌ Support manual deletion requests (POPIA right-to-be-forgotten)

### Verification - Phase 6
- ❌ Can store document in dev (local filesystem)
- ❌ Can store document in staging (S3)
- ❌ Can retrieve document by reference
- ✅ File validation rejects oversized files — `FileSizeValidatorTest` verifies
- ✅ File validation rejects wrong MIME types — `ContentTypeValidatorTest` verifies
- ❌ Image quality validation rejects blurry images
- ❌ Image quality validation rejects images without faces (selfies)
- ❌ EXIF data stripped from uploaded images
- ❌ S3 objects encrypted at rest
- ❌ S3 objects in Cape Town region (verify via S3 console)
- ❌ Presigned URLs work for secure downloads

---

## Phase 7: Biometric Verification Abstraction � HYBRID
**Goal: Face matching and liveness detection with provider abstraction**

**🟢 PRE-REQ**: Port interface (DONE), mock adapter, circuit breaker config
**🔴 POST-REQ**: Rekognition adapter implementation, confidence thresholds, biometric data handling policy

### Verification Port Interface
- ✅ Create BiometricVerificationPort interface in application module (`BiometricVerification.java` in `application.port.out`)
  - ✅ verifyFaceMatch(byte[] selfie, byte[] idPhoto) → VerificationResult
  - ✅ detectLiveness(byte[] selfie) → LivenessResult
  - ✅ detectFaces(byte[] image) → FaceDetectionResult
  - ❌ capabilities() → VerificationCapabilities — 🟢 CAN ADD to existing interface
- ✅ Create FaceMatchResult value object (matched: boolean, confidence: double, reason: String) — inner record `VerificationResult`
- ✅ Create LivenessResult value object (isLive: boolean, confidence: double) — inner record
- ✅ Create FaceDetectionResult value object (facesDetected: int, details: String) — inner record
- ❌ Create VerificationCapabilities (supportsLiveness, supportsFaceMatch, minConfidence) — 🟢 CAN TEMPLATE NOW
- ❌ Create VerificationException hierarchy (FaceNotDetectedException, LowConfidenceException) — 🟢 CAN TEMPLATE NOW

### AWS Rekognition Adapter
- ❌ Add AWS SDK Rekognition dependency (software.amazon.awssdk:rekognition)
- ❌ Create RekognitionClientConfig
- ❌ Create RekognitionVerificationAdapter implementing BiometricVerificationPort
  - ❌ Implement detectFaces (quality check before comparison)
  - ❌ Implement compareFaces (set similarity threshold: 98%)
  - ❌ Implement liveness detection (if supported by Rekognition)
  - ❌ Handle Rekognition errors (face not detected, multiple faces, poor quality)
  - ❌ Log all verification attempts (applicant ID, result, confidence, timestamp)
- ❌ Configure Rekognition region (af-south-1 OR us-east-1 if not available)
- ❌ Add timeout configuration (max 10 seconds per operation)

### Circuit Breaker Pattern — ✅ BUILT (confirmed need: DHA unreliable, Rekognition external)
- ✅ Add Resilience4j dependency (resilience4j-spring-boot3 v2.2.0 in pom.xml)
- ✅ Create generic CircuitBreakerConfig for external services (ResilienceConfig.java + application.yml)
  - ✅ Failure rate threshold: 50% default, 30% unreliable-provider (in application.yml)
  - ✅ Wait duration: 30s default, 60s unreliable-provider (in application.yml)
  - ✅ Permitted calls in half-open: 3 default, 2 unreliable-provider
  - ✅ Sliding window size: 10 default, 5 unreliable-provider
- ✅ Create RetryConfig defaults (3 attempts default, 5 unreliable-provider, exponential backoff x2/x3)
- ✅ Create BulkheadConfig — `default` (25 concurrent) + `unreliable-provider` (10 concurrent, 500ms wait) in application.yml
- ❌ Wrap Rekognition calls in circuit breaker — 🔴 POST-REQ (needs concrete adapter)
- ✅ Log circuit breaker state changes (ResilienceConfig RegistryEventConsumer logs CLOSED→OPEN→HALF_OPEN)
- ❌ Return fallback response when circuit open (manual review required) — 🔴 POST-REQ
- ❌ Expose circuit breaker metrics via Actuator/Micrometer
- ✅ **NOTE**: Named configs: `default` (general) + `unreliable-provider` (DHA-tuned). Rename per system when known.

### Mock Verification Adapter (Dev/Testing) — ✅ DONE
- ✅ Create MockBiometricVerificationAdapter implementing BiometricVerification (@Profile("dev"))
- ✅ Return deterministic results (face match=true, liveness=true, confidence=0.95)
- ❌ Simulate delays (configurable latency)
- ✅ MockIdentityVerificationAdapter also created (ID ending 0000=NOT_FOUND, 9999=DECEASED, else=VERIFIED)

### Provider Factory (Future: Multiple Providers)
- ❌ Create VerificationProviderFactory
- ❌ Support primary provider (Rekognition)
- ❌ Support fallback provider (placeholder for Onfido/Jumio)
- ❌ Implement strategy pattern (try primary, fallback if fails OR confidence too low)
- ❌ Log which provider used for each verification

### Biometric Data Handling (Privacy)
- ❌ Encrypt biometric images immediately after upload (AES-256)
- ❌ Delete biometric images after verification completes (24-hour grace period)
- ❌ Store only verification reference ID and result (not raw biometric data)
- ❌ Log biometric access (who, when, why, IP address)
- ❌ Implement biometric consent check (fail if no consent given)

### Verification - Phase 7
- ❌ Can call Rekognition with test images (two faces)
- ❌ Face match returns confidence score
- ❌ Face match succeeds when faces match (>98% confidence)
- ❌ Face match fails when faces don't match (<98% confidence)
- ❌ Liveness detection works (if Rekognition supports)
- ❌ Face detection works (returns face count and bounding boxes)
- ❌ Circuit breaker opens after repeated failures
- ❌ Circuit breaker recovers to half-open after wait duration
- ❌ Mock adapter returns expected results in dev profile
- ❌ Biometric images deleted after verification

---

## Phase 8: External System Integration ⚡ CONFIRMED SYSTEMS, 🔴 CONTRACTS UNKNOWN
**Goal: Integrate with DHA (government ID verification) and CIF (core banking)**

**🟢 KNOWN**: Two external systems exist (DHA, CIF). DHA is unreliable. SNS→SQS pattern for DHA.
**🔴 UNKNOWN**: API contracts, protocols, request/response shapes, authentication, SLAs.
**⚠️ DO NOT design port interfaces until we've seen actual API documentation or spoken to the teams that own these systems.**

> **What we heard in the meet & greet:**
> - **DHA (Department of Home Affairs)**: Government identity verification API. **"Down quite often"** → team mentioned SNS→SQS.
> - **CIF (Customer Information File)**: Core banking master record. Every customer gets a CIF number. Protocol unknown.
> - We do NOT know: what DHA's API looks like, what "verification" means specifically (ID number lookup? Photo match? Document check?), what CIF's protocol is, or what data flows between us and either system.

### 8a: DHA — What We Know vs Don't Know
- ✅ **KNOW**: DHA exists as an external dependency
- ✅ **KNOW**: DHA is unreliable ("down quite often")
- ✅ **KNOW**: SNS→SQS was mentioned as the integration pattern
- ❌ **DON'T KNOW**: What DHA's API actually does (ID number lookup? Document verification? Both?)
- ❌ **DON'T KNOW**: Request/response format
- ❌ **DON'T KNOW**: Authentication method
- ❌ **DON'T KNOW**: Whether it's REST, SOAP, or something else
- ❌ **DON'T KNOW**: SLA expectations (how long is "down"? minutes? hours? days?)

### 8a: DHA Infrastructure We CAN Prepare — � PARTIALLY BUILT
> These are generic patterns that work regardless of what DHA's API looks like.
- ✅ Resilience4j circuit breaker configuration (default + unreliable-provider configs in application.yml, ResilienceConfig.java logs state changes)
- ✅ Resilience4j retry configuration (exponential backoff: default 3 attempts x2, unreliable-provider 5 attempts x3)
- ❌ SNS→SQS message flow skeleton (topic + queue + DLQ — already partially in localstack-init.sh)
- ❌ Generic async request/response correlation pattern (requestId → match response to original request)
- ❌ Fallback-to-manual-review pattern (when external service is down, flag for human review)
- ❌ **NOTE**: DHA is DIFFERENT from biometric verification (Phase 7). Rekognition compares faces in photos. DHA verifies identity against government records. They may be sequential: Rekognition first, then DHA.

### 8a: DHA Port Interface — 🔴 POST-REQ (need API contract)
- ❌ Create port interface once we know what DHA actually returns
- ❌ Create value objects for DHA request/response once we see the API
- ❌ Create ACL translator once we understand DHA's data model
- ✅ Create mock adapter that mimics real DHA behavior (MockIdentityVerificationAdapter: 0000=NOT_FOUND, 9999=DECEASED, else=VERIFIED)

### 8b: CIF — What We Know vs Don't Know
- ✅ **KNOW**: CIF (Customer Information File) is Acmebank's core banking master record
- ✅ **KNOW**: Every customer gets a CIF number linking their accounts/products
- ✅ **KNOW**: A personal banking customer may already have a CIF → need lookup before create
- ✅ **KNOW**: Other Acmebank divisions are interested in this system → CIF is a shared resource
- ❌ **DON'T KNOW**: Protocol (REST, SOAP, direct DB, internal SDK)
- ❌ **DON'T KNOW**: Who owns the CIF system / who to talk to
- ❌ **DON'T KNOW**: Whether we create CIF entries or just link to existing ones
- ❌ **DON'T KNOW**: Authentication, rate limits, SLAs
- ❌ **Question for Day 1**: What's the CIF integration protocol? Is there existing documentation or an SDK? Who is the system owner?

### 8b: CIF Port Interface — � PORT DONE, CONTRACT UNKNOWN
- ✅ Create port interface (CustomerInformationService.java — findByIdNumber, checkHealth)
- ✅ Create value objects (CustomerReference record, HealthStatus record)
- ❌ Create ACL translator once we understand CIF's data format
- ✅ Create mock adapter for dev/testing (MockCustomerInformationServiceAdapter: 1111=existing, else=new)
- ❌ Determine: REST adapter? SOAP adapter? Direct DB adapter? All are possible.

### Common Integration Infrastructure — � PARTIALLY BUILT
- ✅ Generic HTTP client configuration (HttpClientConfig.java — RestClient.Builder with configurable timeouts)
- ✅ Generic request/response logging with PII sanitization — `RequestResponseLoggingFilter` (DEBUG level, skips actuator, truncates >2KB, PiiMaskingConverter sanitization)
- ✅ Idempotency pattern — `IdempotencyStore` port + `MockIdempotencyStoreAdapter` (ConcurrentHashMap, TTL support)
- ✅ Correlation ID propagation to outbound HTTP calls (HttpClientConfig interceptor reads MDC, sets X-Correlation-ID header)
- ✅ Generic health indicator pattern — `ExternalServiceHealthIndicator` maps circuit breaker state → health + `HealthIndicatorConfig` registers DHA/CIF/biometric

### Verification - Phase 8
- ❌ Resilience4j circuit breaker works (open/half-open/closed transitions)
- ❌ Retry with exponential backoff works for transient failures
- ❌ SNS→SQS message flow works end-to-end (via LocalStack)
- ❌ Request/response correlation works for async pattern
- ❌ Fallback to manual review works when external service is down
- ✅ Idempotency works (duplicate requests return cached response) — `IdempotencyFilter` + `IdempotencyFilterTest` verifies
- ❌ All external calls logged with correlation ID
- ✅ Health indicators expose circuit breaker state — ExternalServiceHealthIndicator maps CLOSED→UP, OPEN→DOWN

---

## Phase 9: API Layer (REST Endpoints) 🔴 POST-REQ
**Goal: RESTful API for web and mobile clients (needs domain model!)**

> **Meeting context**: Mobile app (React.js or React Native) will consume this API.
> Other Acmebank divisions also want to integrate. This means:
> - **External API** (mobile app, potentially third-party partners) — versioned, rate-limited, well-documented
> - **Internal API** (other Acmebank systems: personal banking, etc.) — may have different auth, less rate limiting
> - OpenAPI/SpringDoc becomes HIGH PRIORITY (mobile team needs docs to build against)
> - API must be stateless, JSON-only, designed for mobile-first consumption

### Base Controller Infrastructure
- ❌ Create BaseController abstract class — 🟡 PARTIAL: needs SecurityContext from ADR-005, but correlation ID and response builders CAN be done now
  - ❌ Method to get current user from SecurityContext — 🔴 POST-REQ (ADR-005)
  - ✅ Method to get correlation ID from request — available via MDC / CorrelationIdFilter
  - ❌ Common response builders — 🟢 CAN TEMPLATE NOW
- ✅ Create @ControllerAdvice for exception handling (ApiExceptionHandler — 7 handlers)
- ✅ Create ApiResponse<T> envelope — record with `ok()`, `created()`, `noContent()`, `of()` factory methods, @JsonInclude(NON_NULL)
- ✅ Configure Jackson ObjectMapper (camelCase, ISO-8601 dates — Spring Boot auto-configures; customize via application.yml if needed)
- ❌ Configure content negotiation (application/json default, add hal+json if using HATEOAS)

### Request/Response DTOs
- ❌ Create DTO package structure (api/dto/request, api/dto/response)
- ❌ Create CreateApplicationRequest DTO
  - ❌ applicantFullName (required, 2-100 chars)
  - ❌ applicantIdNumber (required, SA ID format)
  - ❌ applicantEmail (required, valid email)
  - ❌ applicantPhone (required, valid SA phone)
  - ❌ consentGiven (required, must be true)
  - ❌ Add Jakarta Validation annotations (@NotNull, @Email, @Size, etc.)
- ❌ Create ApplicationResponse DTO
  - ❌ id, status, applicantName, submittedAt, links (HATEOAS)
- ❌ Create DocumentUploadRequest DTO (multipart form data)
  - ❌ file (MultipartFile)
  - ❌ documentType (enum: ID_DOCUMENT, PROOF_OF_ADDRESS, SELFIE)
- ❌ Create DocumentResponse DTO
  - ❌ id, documentType, uploadedAt, status, verificationResult
- ❌ Create ErrorResponse DTO (completed in Phase 4)

### DTO Mappers
- ❌ Create ApplicationMapper (domain ↔ DTO)
- ❌ Use MapStruct OR manual mappers (document choice)
- ❌ Map domain entity to response DTO
- ❌ Map request DTO to domain command
- ❌ Handle null values appropriately
- ❌ Don't expose internal IDs or sensitive data in responses

### Application Controller
- ❌ Create ApplicationController (/api/v1/applications)
- ❌ POST /applications - Create application (returns 201 Created with Location header)
- ❌ GET /applications/{id} - Get application status (returns 200 OK OR 404 Not Found)
- ❌ POST /applications/{id}/documents - Upload document (multipart/form-data, returns 201 Created)
- ❌ GET /applications/{id}/documents - List documents (returns 200 OK with list)
- ❌ POST /applications/{id}/submit - Submit for verification (returns 202 Accepted)
- ❌ GET /applications/{id}/status - Poll verification status (returns 200 OK)
- ❌ DELETE /applications/{id} - Cancel application (returns 204 No Content)
- ❌ Add @PreAuthorize annotations for permission checks
- ❌ Add @Valid annotations for request validation
- ❌ Add Swagger/OpenAPI annotations (@Operation, @ApiResponse, @Schema)

### File Upload Handling
- ❌ Configure multipart settings
  - ❌ Max file size: 10MB
  - ❌ Max request size: 50MB (multiple files)
  - ❌ File size threshold: 2KB (for temporary file storage)
- ❌ Create FileUploadController OR add to ApplicationController
- ❌ Validate file before processing (size, type, mime)
- ❌ Return upload progress (if using chunked upload)
- ❌ Support resumable uploads (optional, for poor mobile networks)
- ❌ Generate pre-signed URLs for direct S3 upload (optional, reduces server load)

### API Versioning
- ✅ Use URL path versioning (/api/v{version}/) — @ApiVersion annotation + ApiVersionRequestMappingHandler wired via WebMvcConfig
- ❌ Document versioning strategy in API docs
- ✅ Create V1 controllers initially (TestEntityController uses @ApiVersion(1))
- ❌ Plan for V2 when breaking changes needed

### Request Validation
- ✅ Enable Jakarta Validation (@Valid in controller methods — used in TestEntityController)
- ❌ Create custom validators for:
  - ✅ South African ID number format (13 digits) — @SaIdNumber (no Luhn checksum yet)
  - ✅ South African phone number format (+27 OR 0 prefix) — @SaPhoneNumber
  - ❌ Email domain whitelist/blacklist (if needed) — 🔴 POST-REQ
  - ❌ Document type vs file type compatibility — 🔴 POST-REQ
- ✅ Return 400 Bad Request with field-level errors (ApiExceptionHandler handles MethodArgumentNotValidException)

### Pagination & Filtering
- ✅ Create PagedResponse<T> generic pagination wrapper (api/ package)
  - ✅ from(Page<T>) factory — converts Spring Data Page to framework-independent response
  - ✅ of(content, page, size, totalElements) factory — manual construction
  - ✅ empty(size) factory — empty page response
  - ✅ Content immutable via List.copyOf()
  - ✅ Calculates totalPages, first, last flags
- ❌ Create Pageable request parameters (page, size, sort) — 🔴 POST-REQ (needs endpoints)
- ❌ Support filtering by status, date range — 🔴 POST-REQ
- ❌ Support sorting by multiple fields — 🔴 POST-REQ
- ❌ Limit max page size (100 items max) — 🔴 POST-REQ

### API Documentation (OpenAPI/Swagger) — ✅ FOUNDATION BUILT
- ✅ Add SpringDoc OpenAPI dependency (springdoc-openapi-starter-webmvc-ui v2.6.0)
- ✅ Configure Swagger UI at /swagger-ui.html (in application.yml)
- ✅ Configure OpenAPI spec at /v3/api-docs (in application.yml)
- ✅ Add security scheme to OpenAPI (Bearer JWT placeholder — OpenApiConfig.java)
- ❌ Add @Operation annotations to controllers (description, response codes)
- ❌ Add @Schema annotations to DTOs (field descriptions, examples)
- ❌ Add @ApiResponse annotations (success and error responses)
- ❌ Generate example requests/responses in documentation
- ✅ OpenApiConfig.java created with API info, 3 server definitions (dev/staging/prod), Bearer JWT security scheme
- ❌ **NOTE**: Consider generating OpenAPI spec in CI and sharing as artifact (for mobile team mock server)

### CORS Configuration
- ✅ Define allowed origins (configurable via `cors.allowed-origins` property, defaults: localhost:3000/4200/5173)
- ✅ Define allowed methods (GET, POST, PUT, DELETE, OPTIONS)
- ✅ Define allowed headers (Authorization, Content-Type, X-Correlation-ID, Idempotency-Key, Accept, Origin)
- ✅ Allow credentials (true - for cookies if used)
- ✅ Set max age (3600 seconds for preflight cache)

### Correlation ID Propagation
- ✅ Create CorrelationIdFilter
- ✅ Extract correlation ID from X-Correlation-ID header OR generate UUID
- ✅ Store in MDC (SLF4J Mapped Diagnostic Context)
- ✅ Include in all logs
- ✅ Include in response headers (X-Correlation-ID)
- ✅ Propagate to external service calls (HttpClientConfig correlationIdInterceptor)

### Verification - Phase 9
- ❌ Swagger UI accessible at /swagger-ui.html
- ❌ OpenAPI spec valid (no schema errors)
- ❌ Can create application via POST /api/v1/applications
- ❌ Can retrieve application via GET /api/v1/applications/{id}
- ❌ Can upload document via POST /api/v1/applications/{id}/documents
- ❌ Validation errors return 400 with field details
- ❌ Oversized files rejected with 413 Payload Too Large
- ❌ Wrong file types rejected with 400 Bad Request
- ❌ Authentication required for protected endpoints (401 if missing token)
- ❌ Permissions enforced (403 if insufficient permissions)
- ✅ CORS works (preflight succeeds, browser requests allowed)
- ✅ Correlation ID in response headers
- ❌ Pagination works (page, size, sort parameters)

---

## Phase 10: Event-Driven Infrastructure ⚡ CONFIRMED NEED
**Goal: Domain events and asynchronous messaging (SNS→SQS confirmed for DHA integration)**

**🟢 PRE-REQ**: SNS/SQS setup, event infrastructure, Resilience4j — **CONFIRMED by meet & greet** (DHA unreliable, explicit SNS→SQS mentioned)
**🔴 POST-REQ**: Specific domain events and handlers, outbox pattern requires domain model

> **🚨 Meeting Signal**: The team explicitly mentioned SNS→SQS for DHA integration.
> This phase is no longer speculative — async messaging is a confirmed architectural requirement.
> Other Acmebank divisions wanting to reuse this system also suggests event publishing for cross-org consumption.

### Domain Event Framework
- ✅ Create DomainEvent interface in domain module — `eventId()`, `occurredAt()`, `aggregateId()` (all typed: UUID/Instant)
  - ✅ occurredAt() → Instant
  - ✅ aggregateId() → UUID (stronger typing than String)
  - ✅ eventId() → UUID (added for idempotency tracking)
- ❌ Create domain events: — 🔴 POST-REQ (need domain model)
  - ❌ ApplicationCreated
  - ❌ DocumentUploaded
  - ❌ ApplicationSubmitted
  - ❌ VerificationInitiated
  - ❌ VerificationCompleted (success OR failure)
  - ❌ ApplicationApproved
  - ❌ ApplicationRejected
  - ❌ ManualReviewRequired
- ❌ Use record classes for immutability

### Event Publisher Abstraction
- ✅ Create EventPublisher interface in application module — outbound port with `publish()` + default `publishAll()`
  - ✅ publish(DomainEvent event)
  - ✅ publishAll(List<DomainEvent> events) — default method with null check
- ✅ Create Spring ApplicationEventPublisher adapter (sync, in-process) — `SpringEventPublisherAdapter` @Profile("!dev")
- ❌ Create SQS/SNS adapter (async, distributed) — � CAN BUILD NOW (confirmed SNS→SQS for DHA)

### Transactional Outbox Pattern
- ✅ Create outbox_events table — V004__create_outbox_events_table.sql with 3 indexes
  - ✅ id (UUID), aggregateId, eventType, payload (TEXT), publishedAt, createdAt, status, retryCount
  - ✅ Index on: status+created_at, status+published_at (partial), aggregate_type+aggregate_id
- ✅ Create OutboxEvent entity — JPA entity with `create()` factory, `markPublished()`, `markFailed()`, `incrementRetry()`
- ❌ Modify repositories to insert into outbox table in same transaction as aggregate save
- ✅ Create OutboxPoller scheduled job — polls PENDING every 5s, batch of 50, max 5 retries, marks PUBLISHED/FAILED
  - ✅ Poll unpublished events every 5 seconds (configurable via `outbox.poll-interval-ms`)
  - ✅ Mark as published (set publishedAt timestamp) — SNS/SQS publish step is a placeholder for real adapter
  - ✅ Handle failures (retry with max retries, marks FAILED after 5 attempts)
- ✅ Create OutboxCleanupJob (delete published events older than 7 days) — @Scheduled cron at 3AM daily, configurable retention

### SQS/SNS Integration — 🟢 CAN BUILD NOW (confirmed requirement)
- ✅ Add AWS SDK SQS dependency (software.amazon.awssdk:sqs) — already in pom.xml via BOM 2.25.70
- ✅ Add AWS SDK SNS dependency (software.amazon.awssdk:sns) — already in pom.xml via BOM 2.25.70
- ✅ Create SqsClientConfig (with LocalStack support — @ConditionalOnProperty, endpoint override via AwsProperties)
- ✅ Create SnsClientConfig (with LocalStack support — @ConditionalOnProperty, endpoint override via AwsProperties)
- ❌ Create generic SNS topic + SQS queue + DLQ wiring (reusable pattern)
- ❌ Configure dead letter queue (DLQ) for failed messages
- ❌ Set message retention period (14 days)
- ❌ Set visibility timeout (30 seconds, adjust based on processing time)
- ❌ **NOTE**: LocalStack init script already creates S3 buckets, SNS topics, SQS queues + DLQs.
- ❌ **NOTE**: Specific topic/queue names TBD — we know DHA will use SNS→SQS, but exact message contracts and queue topology require Day 1 spec. Build the generic wiring now; name the queues later.

### Event Consumer Framework
- ✅ Create EventHandler interface (application/port/in/)
  - ✅ handle(DomainEvent event)
  - ✅ canHandle(String eventType) → boolean (default method compares supportedEventType())
- ✅ Create EventHandlerRegistry (infrastructure/config/ — auto-discovers handlers, ConcurrentHashMap routing, duplicate detection)
- ❌ Create SqsMessageConsumer (polls SQS, deserializes, routes to handlers)
- ❌ Implement at-least-once delivery semantics (handle duplicates)
- ❌ Implement idempotency (store processed message IDs)
- ❌ Delete message from queue after successful processing
- ❌ Move to DLQ after max retry attempts (3-5)

### Example Event Handlers
- ❌ Create ApplicationSubmittedHandler
  - ❌ Triggers verification workflow (calls Step Functions OR runs verification directly)
- ❌ Create VerificationCompletedHandler
  - ❌ Updates application status
  - ❌ Sends notification to applicant
- ❌ Create ApplicationApprovedHandler
  - ❌ Calls core banking system to create customer
  - ❌ Sends welcome email

### Verification - Phase 10
- ❌ Domain events published when aggregate changes
- ❌ Events inserted into outbox table in same transaction
- ❌ OutboxPublisher picks up unpublished events
- ❌ Events published to SNS (OR Localstack in dev)
- ❌ SQS consumer picks up messages
- ✅ EventHandlerRegistry routes to correct handler
- ❌ Handler executes successfully
- ❌ Processed message deleted from queue
- ❌ Duplicate messages handled (idempotency)
- ❌ Failed messages moved to DLQ after retries

---

## Phase 11: Workflow Orchestration 🔴 POST-REQ
**Goal: State machine and Step Functions for onboarding workflow (needs domain model!)**

### State Machine Configuration
- ❌ Create workflow-config.yml (state definitions, transitions, permissions)
- ❌ Define ApplicationStatus enum values (DRAFT, SUBMITTED, VERIFYING, VERIFIED, APPROVED, REJECTED, MANUAL_REVIEW)
- ❌ Define allowed state transitions in YAML
- ❌ Define permissions required for each transition
- ❌ Define actions allowed in each state (submit documents, submit application, approve)

### Workflow Engine
- ❌ Create WorkflowEngine service
  - ❌ loadConfiguration() - reads workflow-config.yml
  - ❌ canTransition(from, to) → boolean
  - ❌ allowedActions(currentState) → Set<Action>
  - ❌ nextStates(currentState) → Set<ApplicationStatus>
  - ❌ isTerminalState(state) → boolean
- ❌ Create StateTransitionValidator (enforces workflow rules)
- ❌ Log all state transitions (from, to, user, timestamp, reason)

### Saga Pattern for Distributed Workflows (DDD - Backend Only!)
- ❌ Create Saga interface in domain module (compensating transactions pattern)
- ❌ Create SagaStep interface - execute() and compensate() methods
- ❌ Document Saga use case: Multi-aggregate workflows need rollback capability
  - ❌ Example: Customer onboarding spans Customer/Document/Verification aggregates
  - ❌ If late step fails → compensate earlier steps (maintain consistency)
- ❌ Create SagaContext record (carries data between steps, tracks completed steps)
- ❌ Create OnboardingSaga implementation (STRUCTURE ONLY - no business logic yet)
- ❌ Create SagaRepository to track saga state (persist compensations for audit)
- ❌ Document orchestration vs choreography decision (see `docs/ddd-enhancements.md`):
  - ❌ Orchestration: Central coordinator (Step Functions) - better visibility, easier debugging
  - ❌ Choreography: Events + handlers - more decoupled, harder to trace
- ❌ Note: Saga executor can use AWS Step Functions for orchestration (configure below)
- ❌ Document when to use Saga vs single aggregate transaction:
  - ❌ Single aggregate: Use domain events (Phase 10)
  - ❌ Multiple aggregates: Use Saga (this phase)
  - ❌ Cross-bounded-context: Always use Saga with ACL

### Step Functions State Machine (AWS)
- ❌ Create Step Functions state machine JSON definition
  - ❌ ValidateApplication task (Lambda)
  - ❌ ParallelVerifications (runs 3 branches concurrently):
    - ❌ DocumentVerification task (Lambda)
    - ❌ BiometricVerification task (Lambda)
    - ❌ FICACheck task (Lambda) — may integrate with DHA identity verification
  - ❌ EvaluateResults choice state (all passed OR manual review) — DHA timeout → manual review
  - ❌ ManualReview task (wait for callback token)
  - ❌ ApproveApplication task (Lambda)
  - ❌ RejectApplication task (Lambda)
  - ❌ NotifyApplicant task (Lambda OR SNS)
- ❌ Add error handling (Retry, Catch clauses)
- ❌ Add timeout for each task (30 seconds default, 10 minutes for manual review wait)
- ❌ Configure execution role with necessary permissions

### Lambda Functions (Stubs)
- ❌ Create Lambda function skeleton for each task:
  - ❌ ValidateApplicationFunction
  - ❌ DocumentVerificationFunction
  - ❌ BiometricVerificationFunction
  - ❌ FICACheckFunction
  - ❌ ApproveApplicationFunction
  - ❌ RejectApplicationFunction
  - ❌ NotifyApplicantFunction
- ❌ Package as jar OR Docker image (Java 21 runtime)
- ❌ Configure environment variables (database connection, AWS region)
- ❌ Configure VPC settings (access to RDS, S3)
- ❌ Configure timeout (30 seconds default)
- ❌ Configure memory (1024MB default, increase for image processing)

### Step Functions Integration
- ❌ Add AWS SDK Step Functions dependency (software.amazon.awssdk:sfn)
- ❌ Create StepFunctionsClient
- ❌ Create WorkflowOrchestrator service
  - ❌ startWorkflow(workflowId) - starts Step Functions execution
  - ❌ checkStatus(executionArn) - polls execution status
  - ❌ sendTaskSuccess(taskToken, output) - for callback tasks
  - ❌ sendTaskFailure(taskToken, error) - for callback tasks
- ❌ **POST-REQ**: Store execution ARN in actual domain aggregate (not decided until Day 1 spec)

### Manual Review Queue
- ❌ Create manual_review_tasks table
  - ❌ id, applicationId, taskToken (Step Functions callback token), assignedTo, createdAt, completedAt, decision, reason
- ❌ Create ManualReviewService
  - ❌ createTask(applicationId, taskToken)
  - ❌ assignTask(taskId, reviewerId)
  - ❌ completeTask(taskId, decision, reason)
- ❌ Create ManualReviewController (endpoints for reviewers)
  - ❌ GET /api/v1/reviews - List pending reviews
  - ❌ POST /api/v1/reviews/{id}/assign - Assign to self
  - ❌ POST /api/v1/reviews/{id}/approve - Approve with reason
  - ❌ POST /api/v1/reviews/{id}/reject - Reject with reason

### Saga Pattern Support (Compensation Logic)
- ❌ Define compensating actions for each step:
  - ❌ CreateCustomer → DeleteCustomer (if core banking fails after creation)
  - ❌ ChargeOnboardingFee → RefundFee (if approval fails)
- ❌ Create Saga coordinator (if using saga pattern instead of Step Functions)
- ❌ Store saga state in database (for recovery after failures)
- ❌ Implement compensation execution on failure

### Verification - Phase 11
- ❌ Workflow configuration loads successfully
- ❌ State transition validation works (invalid transitions rejected)
- ❌ Step Functions state machine deploys successfully
- ❌ Can start workflow execution from API
- ❌ Step Functions executes parallel verifications
- ❌ Manual review task created when needed
- ❌ Can complete manual review task (approve OR reject)
- ❌ Step Functions callback works (task success/failure)
- ❌ Workflow completes successfully for auto-approval case
- ❌ Workflow completes successfully for manual approval case
- ❌ Compensation logic executes on failures

---

## Phase 12: Compliance & Audit Trail 🔴 POST-REQ
**Goal: FICA/POPIA compliance infrastructure (needs specific requirements!)**

### Consent Management
- ❌ Create Consent entity
  - ❌ id, applicationId, consentType (BIOMETRIC_PROCESSING, DATA_STORAGE, MARKETING)
  - ❌ granted (boolean), grantedAt, withdrawnAt, ipAddress, userAgent
- ❌ Create ConsentRepository
- ❌ Create ConsentService
  - ❌ grantConsent(applicationId, consentType, ipAddress)
  - ❌ withdrawConsent(applicationId, consentType)
  - ❌ hasConsent(applicationId, consentType) → boolean
- ❌ Validate consent before biometric processing (fail if not granted)
- ❌ Log consent actions to audit trail

### Audit Event Logging
- ❌ Create AuditEvent entity (already created in Phase 2, enhance here)
  - ❌ id, eventType, tableName, recordId, action (CREATE, UPDATE, DELETE, VIEW)
  - ❌ userId, userName, ipAddress, userAgent
  - ❌ changes (JSONB - before/after values), timestamp
- ❌ Create AuditEventRepository
- ❌ Create AuditLogger service
  - ❌ logCreate(entity, user, ipAddress)
  - ❌ logUpdate(entity, changes, user, ipAddress)
  - ❌ logDelete(entity, user, ipAddress)
  - ❌ logAccess(entity, user, ipAddress) - for viewing sensitive data
- ❌ Create @Audited annotation for automatic audit logging
- ❌ Create AuditingAspect (intercepts methods, logs to audit table)
- ❌ Configure 5-year retention for audit events (never delete)

### PII Encryption (Field-Level)
- ❌ Add encryption library (Jasypt OR AWS KMS)
- ❌ Create EncryptionService
  - ❌ encrypt(plainText) → cipherText
  - ❌ decrypt(cipherText) → plainText
- ❌ Create @Encrypted annotation for entity fields
- ❌ Create JPA AttributeConverter for automatic encryption/decryption
- ❌ Encrypt sensitive fields: ID number, tax number, phone (if storing locally)
- ❌ Store encryption keys in AWS Secrets Manager OR KMS
- ❌ Rotate encryption keys regularly (annually)

### PII Masking in Logs
- ✅ Configure Logback with custom pattern
- ✅ Create MaskingConverter (masks ID numbers, phone numbers, emails in logs)
- ✅ Pattern: ID number → first 6 digits + asterisks (YYMMDD*******)
- ✅ Pattern: Email → first char + *** + @domain
- ✅ Pattern: Phone → prefix + asterisks + last 4 digits
- ✅ Test masking works

### Data Deletion Scheduler
- ❌ Create DataRetentionService
  - ❌ findRecordsForDeletion() - 5 years after relationship end
  - ❌ deleteExpiredRecords(recordIds)
  - ❌ anonymizeExpiredRecords(recordIds) - OR anonymize instead of delete
- ❌ Create scheduled job (runs daily at 2 AM)
- ❌ Log all deletions to audit trail (permanent record)
- ❌ Send notification before deletion (30 days notice to customer)

### Right to Be Forgotten (POPIA)
- ❌ Create DataSubjectRequestService
  - ❌ processDataExportRequest(applicantId) → JSON file
  - ❌ processDeletionRequest(applicantId) - delete all personal data
  - ❌ processConsentWithdrawalRequest(applicantId, consentType)
- ❌ Create DataSubjectRequestController (endpoints for data subject rights)
  - ❌ POST /api/v1/data-requests/export - Request data export
  - ❌ POST /api/v1/data-requests/delete - Request deletion
- ❌ Verify legal retention requirements (FICA 5 years overrides deletion)
- ❌ Anonymize data instead of deleting (if retention required)
- ❌ Log all data subject requests

### Data Residency Enforcement
- ❌ Configure all AWS resources in Cape Town region (af-south-1)
- ❌ Verify S3 buckets in correct region (GetBucketLocation API)
- ❌ Verify RDS in correct region
- ❌ Configure cross-region replication ONLY to POPIA-compliant regions
- ❌ Block data transfer to non-compliant regions (IAM policy)

### Verification - Phase 12
- ❌ Consent captured before biometric processing
- ❌ Consent can be withdrawn (sets withdrawnAt timestamp)
- ❌ All CRUD operations logged to audit table
- ❌ All sensitive data access logged (viewed_by, when)
- ❌ PII fields encrypted in database (verify in DB console)
- ❌ PII masked in application logs (check log files)
- ❌ Data export works (returns all data for applicant)
- ❌ Data deletion works (anonymizes OR deletes, respects retention rules)
- ❌ Audit events retained for 5+ years (no automatic deletion)
- ❌ All resources in Cape Town region (verify via AWS console)

---

## Phase 13: Observability (Logging, Metrics, Tracing) 🟢 PRE-REQ
**Goal: Production monitoring and troubleshooting capabilities (abstract infrastructure)**

### Structured Logging
- ✅ Configure Logback with JSON encoder (logstash-logback-encoder)
- ✅ Configure log format:
  - ✅ timestamp (ISO-8601)
  - ✅ level (INFO, WARN, ERROR)
  - ✅ logger (class name)
  - ✅ message
  - ✅ correlationId (from MDC)
  - ✅ userId (from MDC)
  - ✅ environment (dev/staging/prod)
  - ✅ applicationName
  - ✅ hostname
  - ✅ stackTrace (for errors)
- ✅ Configure log levels per environment:
  - ✅ dev: DEBUG for application code, INFO for libraries
  - ✅ staging: INFO for application code, WARN for libraries
  - ✅ prod: WARN for application code, ERROR for libraries
- ✅ Configure log appenders:
  - ✅ Console appender (all environments)
  - ❌ File appender (rolling, 7-day retention) for dev
  - ❌ CloudWatch Logs appender for staging/prod

### Correlation ID Filter
- ✅ Create CorrelationIdFilter (already started in Phase 9, enhance here)
- ✅ Extract correlation ID from request header (X-Correlation-ID)
- ✅ Generate UUID if not present
- ✅ Store in MDC (Mapped Diagnostic Context)
- ✅ Include in all log statements automatically
- ✅ Include in response headers
- ❌ Propagate to external service calls (add to HTTP headers)
- ❌ Propagate to async operations (copy MDC to virtual threads)

### Request/Response Logging
- ✅ ~~RequestLoggingFilter~~ — REMOVED (duplicate of RequestResponseLoggingFilter which has PII masking + DEBUG level)
- ✅ RequestResponseLoggingFilter (Order HIGHEST+10, DEBUG, PII masking, skips actuator)
- ✅ Log HTTP method, URI, query parameters, headers (sanitize auth tokens)
- ✅ Log request body for POST/PUT (limit size, sanitize PII)
- ✅ Log response status code, execution time
- ❌ Log external service calls (URL, method, status, duration)
- ✅ Don't log sensitive data (passwords, tokens, biometric data)

### Metrics (Micrometer + Prometheus)
- ✅ Configure Micrometer with Prometheus registry
- ✅ Expose metrics endpoint: /actuator/prometheus
- ❌ Add custom metrics:
  - ❌ applications_created_total (counter, tags: status)
  - ❌ applications_submitted_total (counter)
  - ❌ documents_uploaded_total (counter, tags: documentType)
  - ❌ verifications_completed_total (counter, tags: result)
  - ❌ verifications_duration_seconds (histogram, tags: provider)
  - ❌ approvals_total (counter, tags: automatic vs manual)
  - ❌ rejections_total (counter, tags: reason)
  - ❌ manual_reviews_pending (gauge)
  - ❌ api_request_duration_seconds (histogram, tags: endpoint, status)
  - ❌ external_service_calls_total (counter, tags: service, result)
- ✅ Add JVM metrics (heap, GC, threads) — auto-exposed by spring-boot-starter-actuator + Micrometer
- ✅ Add database metrics (HikariCP pool, query duration) — auto-exposed by actuator with spring-boot-starter-data-jpa
- ❌ Add cache metrics (hit rate, evictions) — 🔴 POST-REQ (needs caching implementation)

### Distributed Tracing
- ❌ Add Micrometer Tracing dependencies
- ❌ Configure OpenTelemetry OR Zipkin
- ❌ Create trace spans for:
  - ❌ HTTP requests (automatic)
  - ❌ Database queries (automatic)
  - ❌ External service calls (manual)
  - ❌ Async operations (manual, propagate context)
  - ❌ Step Functions executions
- ❌ Add span tags: userId, applicationId, operation, result
- ❌ Configure sampling rate (1% in prod, 100% in dev)
- ❌ Send traces to AWS X-Ray OR Jaeger OR Zipkin

### Health Checks
- ✅ Configure actuator health endpoint: /actuator/health
- ❌ Create custom health indicators:
  - ❌ DatabaseHealthIndicator (check database connection)
  - ❌ S3HealthIndicator (check S3 bucket access)
  - ❌ RekognitionHealthIndicator (check Rekognition API)
  - ❌ ExternalServiceHealthIndicator (generic pattern — reuse for DHA, CIF, etc. once integrated)
  - ❌ SqsHealthIndicator (check SQS queue accessibility — confirmed need)
- ❌ Configure health check details (show details only to authenticated users)
- ✅ Configure readiness probe (checks all dependencies)
- ✅ Configure liveness probe (checks application is running, not dependencies)
- ✅ Return 200 OK if healthy, 503 Service Unavailable if unhealthy

### Graceful Shutdown
- ✅ Configure graceful shutdown period (30 seconds)
- ✅ Stop accepting new requests immediately
- ✅ Complete in-flight requests before shutting down
- ❌ Close database connections gracefully
- ❌ Flush logs before shutdown
- ❌ Deregister from load balancer

### Log Aggregation (CloudWatch Logs)
- ❌ Create CloudWatch Logs log group (/aws/ecs/onboarding-service)
- ❌ Configure log retention period (7 days for dev, 30 days for staging, 90 days for prod)
- ❌ Create log streams per container instance
- ❌ Set up metric filters (error count, warning count)
- ❌ Set up log insights queries (saved queries for common investigations)

### Verification - Phase 13
- ✅ Logs in JSON format with all required fields
- ✅ Correlation ID in every log statement
- ✅ Correlation ID in response headers
- ✅ PII masked in logs (ID numbers, emails, phones)), email (first char+***@domain), phone (+27xx*****xx). 14 tests.*
- ✅ Request/response logged for all API calls
- ✅ Metrics visible at /actuator/prometheus
- ❌ Custom business metrics increment correctly
- ✅ Health checks return correct status
- ❌ Health check fails when database down
- ❌ Traces visible in tracing backend (X-Ray/Jaeger)
- ❌ Span tags populated correctly
- ❌ Logs aggregated in CloudWatch Logs
- ❌ Can search logs by correlation ID

---

## Phase 14: Testing Infrastructure 🟢 PRE-REQ
**Goal: Comprehensive test suite for quality assurance (abstract test patterns)**

### Test Dependencies
- ✅ Add JUnit 5 (Jupiter)
- ✅ Add AssertJ (fluent assertions)
- ✅ Add Mockito (mocking)
- ✅ Add Testcontainers (PostgreSQL, Localstack, Redis)
- ✅ Add REST Assured (API testing)
- ✅ Add Spring Boot Test
- ✅ Add ArchUnit (architecture validation)
- ✅ Add Awaitility (async testing)

### Unit Tests (Domain & Application Layer)
- ❌ Test domain entities (business logic, validation, state transitions)
- ❌ Test value objects (immutability, validation, equality)
- ❌ Test use cases (application services, orchestration)
- ❌ Test mappers (DTO ↔ domain)
- ❌ Test validators
- ❌ Test utilities
- ❌ NO Spring context in unit tests (pure Java, fast execution <5ms per test)
- ❌ Use Mockito for dependencies
- ❌ Aim for >80% code coverage (domain and application modules)

### Integration Tests (Infrastructure Layer)
- ❌ Create AbstractIntegrationTest base class
  - ❌ Starts Testcontainers (PostgreSQL, Redis, Localstack)
  - ❌ Configures test profile
  - ❌ Provides test data builders
  - ❌ Rolls back transactions after each test
- ❌ Test repositories (database access, queries, transactions)
- ❌ Test JPA mappings (entities, relationships, cascade)
- ❌ Test storage adapters (S3, local filesystem)
- ❌ Test external service adapters (Rekognition, core banking - use Localstack OR WireMock)
- ❌ Test event publishing (SQS/SNS)
- ❌ Test configuration loading

### Controller Tests (API Layer)
- ❌ Create AbstractControllerTest base class
  - ❌ Configures MockMvc
  - ❌ Configures security context (mock authentication)
  - ❌ Provides JSON assertion helpers
- ❌ Test REST endpoints (request/response, status codes, error handling)
- ❌ Test authentication (401 when missing token)
- ❌ Test authorization (403 when insufficient permissions)
- ❌ Test validation (400 when invalid input)
- ❌ Test CORS (OPTIONS preflight)
- ❌ Test file uploads (multipart)
- ❌ Test pagination
- ❌ Use @WebMvcTest for focused tests (without full Spring context)

### Architecture Tests (ArchUnit)
- ✅ Create ArchitectureTest class
- ✅ Enforce module dependencies:
  - ✅ domain module has no dependencies on other modules
  - ✅ application module depends only on domain
  - ✅ infrastructure module depends on application and domain
- ✅ Enforce naming conventions:
  - ✅ Controllers end with "Controller"
  - ✅ Services end with "Service"
  - ✅ Repositories end with "Repository"
- ❌ Enforce annotation usage: — 🟢 CAN ADD to ArchitectureTest.java NOW
  - ✅ @Repository only in infrastructure module
  - ✅ @Service in application OR infrastructure modules
  - ❌ @RestController only in infrastructure module
- ❌ Enforce layering:
  - ✅ No cyclic dependencies
  - ✅ Controllers call services, not repositories directly
- ✅ Enforce no Spring in domain module:
  - ✅ No @Entity, @Component, @Autowired in domain module

### Test Data Builders — 🔴 POST-REQ (need domain entities first)
- ❌ Create builder pattern for entities (ApplicationBuilder, UserBuilder)
- ❌ Create FICA-compliant test data (valid SA ID numbers, addresses)
- ❌ Create test fixtures (sample documents, images)
- ❌ Create test users with different roles (applicant, reviewer, admin)

### Contract Tests (API)
- ❌ Add Spring Cloud Contract OR Pact dependency
- ❌ Define API contracts (request/response schemas)
- ❌ Generate tests from contracts
- ❌ Verify provider honors contracts
- ❌ Verify consumer expectations match contracts
- ❌ Share contracts with frontend team (for mock server)

### Load Testing
- ❌ Choose load testing tool (Gatling, JMeter, OR k6)
- ❌ Create load test scenarios:
  - ❌ Scenario 1: Create application (ramp up to 100 req/sec)
  - ❌ Scenario 2: Upload documents (ramp up to 50 req/sec)
  - ❌ Scenario 3: Submit for verification (ramp up to 50 req/sec)
  - ❌ Scenario 4: Poll status (constant 200 req/sec)
- ❌ Define performance targets:
  - ❌ p95 response time: <200ms for read operations
  - ❌ p95 response time: <500ms for write operations
  - ❌ p99 response time: <1000ms for all operations
  - ❌ Throughput: 10,000 applications/day (sustained)
  - ❌ Error rate: <0.1%
- ❌ Run load tests in staging environment
- ❌ Generate performance reports
- ❌ Identify bottlenecks (database, external services, CPU, memory)

### Chaos Engineering (Optional, Advanced)
- ❌ Use Chaos Monkey for Spring Boot
- ❌ Introduce random failures:
  - ❌ Kill database connections randomly
  - ❌ Introduce latency to external services
  - ❌ Throw random exceptions
  - ❌ Simulate high CPU/memory usage
- ❌ Verify circuit breakers activate
- ❌ Verify retry logic works
- ❌ Verify graceful degradation

### Verification - Phase 14
- ❌ Unit tests run without Spring context (<1 second total)
- ❌ Integration tests run with Testcontainers (<30 seconds total)
- ❌ Controller tests run with MockMvc (<10 seconds total)
- ❌ Architecture tests pass (enforce boundaries)
- ❌ Code coverage >80% (for new code)
- ❌ API contract tests pass (provider and consumer)
- ❌ Load tests show performance targets met
- ❌ Can run all tests in CI pipeline (<5 minutes total)

---

## Phase 15: Local Development Environment 🟢 PRE-REQ
**Goal: Docker Compose for full-stack local development**

### Dockerfile (Multi-Stage Build)
- ✅ Create Dockerfile with multi-stage build
- ✅ Stage 1: Build stage (Maven/Gradle build)
  - ✅ Base image: eclipse-temurin:21-jdk
  - ✅ Copy source code
  - ✅ Run build (./mvnw package OR ./gradlew build)
  - ✅ Skip tests in Docker build (run in CI instead)
- ✅ Stage 2: Runtime stage
  - ✅ Base image: eclipse-temurin:21-jre-alpine (smaller)
  - ✅ Copy jar from build stage
  - ✅ Create non-root user (appuser)
  - ✅ Set working directory (/app)
  - ✅ Expose port 8080
  - ✅ Add health check (curl http://localhost:8080/actuator/health)
  - ✅ Set entrypoint: java -jar app.jar
- ✅ Configure JVM options:
  - ✅ -XX:+UseContainerSupport (use container memory limits)
  - ✅ -XX:MaxRAMPercentage=75.0 (use 75% of container memory)
  - ✅ -XX:+UseZGC OR -XX:+UseG1GC (garbage collector)
  - ✅ -Djava.security.egd=file:/dev/./urandom (faster startup)
- ✅ Optimize layers (dependencies change less than source code)

### Docker Compose (Full Stack)
- ✅ Create docker-compose.yml
- ✅ Add postgres service:
  - ✅ Image: postgres:15-alpine
  - ✅ Environment: POSTGRES_DB, POSTGRES_USER, POSTGRES_PASSWORD
  - ✅ Ports: 5432:5432
  - ✅ Volumes: persist data (./data/postgres), init scripts (./scripts/init-db.sql)
  - ✅ Health check: pg_isready command
- ~~✅ Add redis service:~~ → **Removed** (add when rate limiting/caching needed)
  - ~~✅ Image: redis:7-alpine~~
  - ~~✅ Ports: 6379:6379~~
  - ~~✅ Command: redis-server --appendonly yes (persistence)~~
  - ~~✅ Volumes: persist data (./data/redis)~~
- ✅ Add localstack service (AWS services mock):
  - ✅ Image: localstack/localstack:latest
  - ✅ Environment: SERVICES=s3,sns,sqs,secretsmanager,kms
  - ✅ Environment: DEFAULT_REGION=af-south-1
  - ✅ Ports: 4566:4566
  - ✅ Volumes: init scripts (./scripts/localstack-init.sh)
- ✅ Add application service:
  - ✅ Build: Dockerfile
  - ✅ Depends on: postgres, localstack (Redis removed)
  - ✅ Environment: SPRING_PROFILES_ACTIVE=dev
  - ✅ Environment: Database connection (host, port, user, password)
  - ~~✅ Environment: Redis connection~~ → **Removed** (Redis not in use)
  - ✅ Environment: AWS_ENDPOINT=http://localstack:4566
  - ✅ Ports: 8080:8080
  - ❌ Volumes: mount source for hot reload (optional)
  - ✅ Health check: curl http://localhost:8080/actuator/health
- ✅ Add pgAdmin service (optional, for database UI):
  - ✅ Image: dpage/pgadmin4
  - ✅ Ports: 5050:80
  - ✅ Environment: PGADMIN_DEFAULT_EMAIL, PGADMIN_DEFAULT_PASSWORD
- ❌ Create docker-compose.override.yml for local customization (gitignored)

### Initialization Scripts
- ✅ Create scripts/init-db.sql (for PostgreSQL)
  - ✅ Create database
  - ❌ Create schemas if needed
  - ✅ Create extensions (uuid-ossp, pgcrypto)
- ✅ Create scripts/localstack-init.sh (for Localstack)
  - ✅ Create S3 buckets
  - ✅ Create SNS topics
  - ✅ Create SQS queues
  - ❌ Set up permissions

### Development Tools
- ✅ Add spring-boot-devtools dependency
- ❌ Configure hot reload (automatic restart on code changes)
- ❌ Configure LiveReload (browser auto-refresh)
- ❌ Exclude certain paths from restart (static resources)
- ✅ Configure debug port (5005) in docker-compose — port mapping `5005:5005` exists

### Seed Data (Dev Only)
- ❌ Create seed data script (SQL OR Java)
- ❌ Create sample applications in various states
- ❌ Create sample users with different roles
- ❌ Create sample documents (mock files)
- ❌ Run seed script automatically in dev profile

### Verification - Phase 15
- ❌ `docker-compose up` starts all services
- ❌ Application connects to PostgreSQL
- ~~❌ Application connects to Redis~~ → **Removed** (Redis not in use)
- ❌ Application connects to Localstack (S3, SQS, SNS)
- ❌ Database migrations run automatically
- ❌ Seed data loaded (dev only)
- ❌ Can access Swagger UI from host: http://localhost:8080/swagger-ui.html (requires SpringDoc dependency — Phase 9)
- ❌ Can access pgAdmin from host: http://localhost:5050
- ❌ Hot reload works (change code, application restarts)
- ❌ Health check passes: http://localhost:8080/actuator/health
- ✅ Can debug application (attach debugger to port 5005) — port mapped in docker-compose

---

## Phase 16: Infrastructure as Code (Terraform) 🟢 PRE-REQ
**Goal: Automated AWS infrastructure provisioning (abstract templates)**

### Terraform Project Structure
- ❌ Create terraform/ directory
- ❌ Create terraform/main.tf (root module)
- ❌ Create terraform/variables.tf (input variables)
- ❌ Create terraform/outputs.tf (output values)
- ❌ Create terraform/terraform.tf (provider and backend configuration)
- ❌ Create terraform/modules/ directory (reusable modules)
- ❌ Create environment-specific tfvars:
  - ❌ terraform/dev.tfvars
  - ❌ terraform/staging.tfvars
  - ❌ terraform/prod.tfvars

### Remote State Configuration
- ❌ Create S3 bucket for Terraform state (manually OR separate Terraform project)
- ❌ Enable versioning on state bucket
- ❌ Enable encryption on state bucket
- ❌ Configure DynamoDB table for state locking
- ❌ Configure backend in terraform.tf:
  - ❌ backend "s3" { bucket, key, region, dynamodb_table }
- ❌ Document state management procedures

### VPC Module
- ❌ Create terraform/modules/vpc/
- ❌ Create VPC (10.0.0.0/16)
- ❌ Create public subnets (2 AZs for high availability)
- ❌ Create private subnets (2 AZs)
- ❌ Create Internet Gateway (for public subnets)
- ❌ Create NAT Gateway (for private subnets to access internet)
- ❌ Create route tables (public and private)
- ❌ Create network ACLs (allow necessary traffic, deny rest)
- ❌ Tag all resources (Environment, Project, ManagedBy)

### RDS PostgreSQL Module
- ❌ Create terraform/modules/rds/
- ❌ Create DB subnet group (private subnets)
- ❌ Create security group (allow traffic only from ECS security group)
- ❌ Create RDS instance:
  - ❌ Engine: postgres
  - ❌ Engine version: 15.4 OR latest
  - ❌ Instance class: db.t4g.micro (dev), db.t4g.small (staging), db.r6g.large (prod)
  - ❌ Allocated storage: 20GB (dev), 100GB (staging), 500GB (prod)
  - ❌ Storage type: gp3
  - ❌ Storage encrypted: true
  - ❌ KMS key: aws/rds OR custom KMS key
  - ❌ Multi-AZ: false (dev), false (staging), true (prod)
  - ❌ Backup retention period: 7 days (dev), 7 days (staging), 30 days (prod)
  - ❌ Backup window: 03:00-04:00 UTC
  - ❌ Maintenance window: Sun:04:00-Sun:05:00 UTC
  - ❌ Deletion protection: false (dev), false (staging), true (prod)
- ❌ Create read replica (staging/prod only)
- ❌ Store database password in AWS Secrets Manager
- ❌ Output: connection endpoint, port, database name

### S3 Module
- ❌ Create terraform/modules/s3/
- ❌ Create S3 bucket for document storage
  - ❌ Bucket name: acmebank-onboarding-documents-{environment}
  - ❌ Region: af-south-1 (Cape Town - POPIA compliance)
  - ❌ Versioning: enabled
  - ❌ Encryption: AES-256 OR KMS
  - ❌ Public access block: block all public access
  - ❌ Lifecycle policy: transition to Glacier after 1 year, delete after 5 years
- ❌ Create S3 bucket for logs
  - ❌ Server access logging for document bucket
- ❌ Create bucket policy (allow access only from ECS task role)
- ❌ Output: bucket ARN, bucket name

### ECS Fargate Module
- ❌ Create terraform/modules/ecs/
- ❌ Create ECS cluster
- ❌ Create task definition:
  - ❌ Container image: ECR image URI
  - ❌ CPU: 256 (0.25 vCPU) for dev, 512 (0.5 vCPU) for staging, 1024 (1 vCPU) for prod
  - ❌ Memory: 512MB (dev), 1GB (staging), 2GB (prod)
  - ❌ Environment variables: profile, region, database connection, etc.
  - ❌ Secrets: database password, JWT secret (from Secrets Manager)
  - ❌ Port mappings: 8080:8080
  - ❌ Logging: CloudWatch Logs
  - ❌ Health check: /actuator/health endpoint
- ❌ Create ECS service:
  - ❌ Launch type: FARGATE
  - ❌ Desired count: 1 (dev), 2 (staging), 3 (prod)
  - ❌ Deployment: rolling update
  - ❌ Network configuration: private subnets, security group
  - ❌ Load balancer: application load balancer
  - ❌ Auto-scaling: target tracking (CPU 70%, memory 80%)
- ❌ Create application load balancer:
  - ❌ Scheme: internet-facing
  - ❌ Subnets: public subnets (2 AZs)
  - ❌ Security group: allow 443 from internet, 80 redirect to 443
  - ❌ Target group: ECS tasks, health check /actuator/health
  - ❌ Listeners: HTTPS (443) with SSL certificate, HTTP (80) redirect to HTTPS
- ❌ Create IAM task execution role (for pulling images, accessing Secrets Manager)
- ❌ Create IAM task role (for S3 access, Rekognition access, SQS/SNS)
- ❌ Output: load balancer DNS, service name

### Lambda Module (For Step Functions Tasks)
- ❌ Create terraform/modules/lambda/
- ❌ Create Lambda function resource for each task:
  - ❌ Function name, description
  - ❌ Runtime: java21
  - ❌ Handler: handler class
  - ❌ Code: S3 bucket + key OR local zip/jar file
  - ❌ Memory: 512MB (default), 1024MB (for image processing)
  - ❌ Timeout: 30 seconds (default), 300 seconds (for long tasks)
  - ❌ Environment variables: database connection, AWS region, etc.
  - ❌ VPC configuration: private subnets, security group (for RDS access)
  - ❌ IAM role: permissions for RDS, S3, Rekognition, Step Functions
- ❌ Create CloudWatch Logs log group (retention 7 days)
- ❌ Output: function ARN, function name

### Step Functions Module
- ❌ Create terraform/modules/stepfunctions/
- ❌ Create Step Functions state machine:
  - ❌ Definition: JSON state machine definition (from Phase 11)
  - ❌ Replace Lambda ARNs with Terraform outputs
  - ❌ IAM role: permissions to invoke Lambda functions
  - ❌ Logging: CloudWatch Logs
- ❌ Output: state machine ARN

### SNS/SQS Module — ⚡ CONFIRMED NEED (specific resources TBD)
- ❌ Create terraform/modules/messaging/
- ❌ Create parameterized SNS topic resource (name as variable, reusable)
- ❌ Create parameterized SQS queue resource (name as variable, + DLQ)
- ❌ Create SNS→SQS subscription resource
- ❌ Create queue policies (allow SNS to send messages)
- ❌ Configure message retention: 14 days
- ❌ Configure visibility timeout: 30 seconds
- ❌ Configure DLQ max receive count: 3
- ❌ Output: topic ARNs, queue URLs
- ❌ **NOTE**: Specific topic/queue names (for DHA, onboarding events, etc.) will be added once message contracts are known. Build the reusable Terraform module now.

### Secrets Manager Module
- ❌ Create terraform/modules/secrets/
- ❌ Create secrets:
  - ❌ Database password (generated, random)
  - ❌ JWT secret key (generated, random)
  - ❌ OAuth2 client secrets
- ❌ Create IAM policy for secret access
- ❌ Configure automatic rotation (if supported)
- ❌ Output: secret ARNs

### CloudWatch Module (Monitoring & Alerting)
- ❌ Create terraform/modules/monitoring/
- ❌ Create CloudWatch dashboard (custom metrics, ECS, RDS, Lambda)
- ❌ Create CloudWatch alarms:
  - ❌ RDS CPU utilization >80% (warning)
  - ❌ RDS free storage <10GB (warning)
  - ❌ RDS connection count >80% of max (warning)
  - ❌ ECS CPU utilization >80% (warning)
  - ❌ ECS memory utilization >80% (warning)
  - ❌ ALB 5xx error rate >1% (critical)
  - ❌ ALB target response time p95 >1s (warning)
  - ❌ SQS queue depth >1000 (warning)
  - ❌ Lambda errors >10 in 5 minutes (critical)
- ❌ Create SNS topic for alerts
- ❌ Subscribe email/SMS/PagerDuty to alert topic
- ❌ Output: dashboard URL, alarm ARNs

### ACM (SSL Certificate)
- ❌ Create terraform/modules/acm/
- ❌ Request SSL certificate (*.acmebank.com OR specific subdomain)
- ❌ Configure DNS validation (Route53 records)
- ❌ Attach certificate to ALB HTTPS listener
- ❌ Output: certificate ARN

### WAF Module (Optional, Security Hardening)
- ❌ Create terraform/modules/waf/
- ❌ Create WAF web ACL
- ❌ Add rules:
  - ❌ Rate limiting: 2000 requests per 5 minutes per IP
  - ❌ Geo blocking: block countries outside South Africa (optional)
  - ❌ Common attack protection (SQL injection, XSS)
  - ❌ Known bad inputs (Core Rule Set)
- ❌ Associate with ALB
- ❌ Output: web ACL ARN

### Resource Tagging Strategy
- ❌ Define mandatory tags:
  - ❌ Environment (dev, staging, prod)
  - ❌ Project (onboarding-service)
  - ❌ ManagedBy (terraform)
  - ❌ CostCenter (for billing)
  - ❌ Owner (team email)
- ❌ Apply tags to all resources
- ❌ Document tagging policy

### Cost Optimization
- ❌ Use t4g (ARM-based, cheaper) for non-critical resources
- ❌ Use Spot instances for non-prod environments (optional)
- ❌ Enable S3 Intelligent-Tiering
- ❌ Use RDS reserved instances for prod (after stable usage established)
- ❌ Set up AWS Budgets (monthly spend alerts)
- ❌ Set up Cost Explorer tags (track costs by environment, project)

### Environment Variables Configuration
- ❌ dev.tfvars: minimal resources, single AZ, t4g.micro instances
- ❌ staging.tfvars: moderate resources, multi-AZ, t4g.small instances
- ❌ prod.tfvars: high availability, multi-AZ, r6g.large instances, backups, deletion protection

### Verification - Phase 16
- ❌ `terraform init` succeeds (backend, providers)
- ❌ `terraform validate` passes (syntax valid)
- ❌ `terraform plan -var-file=dev.tfvars` shows expected resources
- ❌ `terraform apply -var-file=dev.tfvars` creates infrastructure (dev environment)
- ❌ VPC created with correct CIDR, subnets, route tables
- ❌ RDS instance created, accessible from ECS
- ❌ S3 buckets created in Cape Town region, encrypted
- ❌ ECS cluster created, service running, healthy
- ❌ ALB created, routing traffic to ECS tasks
- ❌ Lambda functions created, can be invoked
- ❌ Step Functions state machine created, can start execution
- ❌ SNS/SQS created, messages can be sent/received
- ❌ Secrets stored in Secrets Manager
- ❌ CloudWatch alarms created
- ❌ Can access application via ALB DNS: https://alb-dns.af-south-1.elb.amazonaws.com
- ❌ Can tear down: `terraform destroy -var-file=dev.tfvars`

---

## Phase 17: CI/CD Pipeline � HYBRID
**Goal: Automated build, test, and deployment**

**🟢 PRE-REQ**: CI quality gates (DONE), git hooks (DONE), Dependabot (DONE)
**🔴 POST-REQ**: Deployment pipeline (needs Terraform/AWS infrastructure from Phase 16)

### CI Platform Choice
- ✅ Choose CI/CD platform — **GitHub Actions** (quality-gates.yml exists)
- ❌ Document choice in ADR

### Build Pipeline (CI) — ✅ IMPLEMENTED via `.github/workflows/quality-gates.yml`
- ✅ Create pipeline configuration file (`.github/workflows/quality-gates.yml`)
- ✅ Trigger on: push to main branch, pull requests
- ✅ **Build Gate**: Compile, Spotless format check, license compliance
- ✅ **Test Gate**: Unit tests, integration tests, JaCoCo coverage report upload
- ✅ **Quality Gate**: SpotBugs (Max effort, Low threshold), PMD (bestpractices + errorprone)
- ✅ **Security Gate**: Gitleaks secret detection, Trivy Dockerfile scan (HIGH/CRITICAL blocking), Trivy dependency scan (HIGH/CRITICAL warn-only)
- ✅ **Summary Gate**: All 4 gates must pass (gates-passed job)
- ❌ Stage: Build Docker Image
  - ❌ Authenticate to ECR (AWS credentials)
  - ❌ Build Docker image: docker build -t app:$VERSION .
  - ❌ Tag image: app:$VERSION, app:$BRANCH, app:latest
  - ❌ Push image to ECR
- ❌ Stage: Generate Artifacts
  - ❌ Create release notes (from Git commits)
  - ❌ Generate OpenAPI spec (from Swagger annotations)
  - ❌ Archive artifacts (jar, docs, OpenAPI spec)

### Deployment Pipeline (CD)
- ❌ Stage 1: Deploy to Dev (Automatic on main branch)
  - ❌ Run Terraform plan (dev.tfvars)
  - ❌ Apply Terraform (if plan approved OR auto-approve for dev)
  - ❌ Update ECS task definition (new image version)
  - ❌ Deploy to ECS (rolling update)
  - ❌ Wait for health checks to pass
  - ❌ Run smoke tests (basic API calls)
- ❌ Stage 2: Deploy to Staging (Manual approval required)
  - ❌ Manual approval gate (team lead OR release manager)
  - ❌ Run Terraform plan (staging.tfvars)
  - ❌ Apply Terraform
  - ❌ Update ECS task definition
  - ❌ Deploy to ECS (blue-green deployment for zero-downtime)
  - ❌ Run smoke tests
  - ❌ Run regression tests (subset of integration tests)
  - ❌ Run load tests (validate performance)
- ❌ Stage 3: Deploy to Prod (Manual approval required)
  - ❌ Manual approval gate (senior engineer + product owner)
  - ❌ Run Terraform plan (prod.tfvars)
  - ❌ Apply Terraform (with extra caution)
  - ❌ Create backup snapshot (RDS, S3)
  - ❌ Update ECS task definition
  - ❌ Deploy to ECS (canary deployment: 10% → 50% → 100%)
  - ❌ Monitor metrics (error rate, latency, CPU, memory)
  - ❌ Run smoke tests
  - ❌ Wait 15 minutes for canary validation
  - ❌ Rollback if errors detected (automatic OR manual)
  - ❌ Complete rollout if healthy
  - ❌ Send deployment notification (Slack, email)

### Rollback Procedures
- ❌ Create rollback script (revert to previous ECS task definition)
- ❌ Document rollback procedures in RUNBOOK.md
- ❌ Test rollback in staging environment
- ❌ Configure automatic rollback on health check failures

### Environment Promotion Strategy
- ❌ Dev: automatic deployment on merge to main
- ❌ Staging: manual approval + automated tests
- ❌ Prod: manual approval + canary deployment + monitoring
- ❌ Document promotion criteria (all tests pass, security scan clean, approval obtained)

### Release Versioning
- ❌ Use semantic versioning: MAJOR.MINOR.PATCH (e.g., 1.0.0)
- ❌ Auto-increment version on merge to main (PATCH)
- ❌ Manual increment for MINOR/MAJOR versions
- ❌ Tag releases in Git (v1.0.0)
- ❌ Create GitHub/GitLab releases with release notes

### Secrets Management in CI/CD
- ❌ Store AWS credentials in CI platform secrets (GitHub Secrets OR GitLab CI Variables)
- ❌ Use IAM roles for CI/CD pipeline (prefer over access keys)
- ❌ Store Docker registry credentials
- ❌ Never log secrets in CI output
- ❌ Rotate CI secrets regularly

### Notifications
- ❌ Send build status to Slack (success, failure)
- ❌ Send deployment status to Slack
- ❌ Send deployment failure alerts to PagerDuty OR OpsGenie
- ❌ Send production deployment notifications to team email

### Verification - Phase 17
- ❌ CI pipeline triggers on git push
- ❌ All stages execute in order
- ❌ Unit tests pass (<30 seconds)
- ❌ Integration tests pass (<2 minutes)
- ❌ Code quality checks pass (coverage >80%, complexity <15)
- ❌ Security scans pass (no high/critical vulnerabilities)
- ❌ Docker image builds and pushes to ECR
- ❌ Deployment to dev succeeds automatically
- ❌ Deployment to staging requires manual approval
- ❌ Deployment to prod requires manual approval
- ❌ Smoke tests pass after deployment
- ❌ Can rollback to previous version
- ❌ Notifications sent to Slack
- ❌ Release tagged in Git

---

## Phase 18: Operations & Documentation 🟡 HYBRID
**Goal: Operational readiness and team documentation**

**🟢 PRE-REQ**: Infrastructure runbooks, HOWTOs (generic)
**🔴 POST-REQ**: API docs, business process docs (domain-specific)

### Runbooks
- ✅ Create RUNBOOK.md (operational procedures)
- ❌ Document: How to deploy manually (emergency)
- ❌ Document: How to rollback a deployment
- ❌ Document: How to access production logs
- ❌ Document: How to connect to RDS database (emergency only)
- ❌ Document: How to manually trigger Step Functions execution
- ❌ Document: How to process manual review tasks
- ❌ Document: How to handle failed verifications
- ❌ Document: How to respond to security incidents
- ❌ Document: How to handle data subject requests (export, deletion)

### Troubleshooting Guide
- ✅ Create TROUBLESHOOTING.md
- ✅ Document: Application won't start (" Connection refused)
- ✅ Document: High latency (check RDS load, cache hit rate, external services)
- ❌ Document: Authentication failures (check JWT secret, OAuth2 config)
- ❌ Document: File uploads failing (check S3 permissions, bucket existence)
- ❌ Document: Verifications timing out (check Rekognition limits, circuit breaker state)
- ✅ Document: Database connection pool exhausted (check pool size, active connections)
- ✅ Document: Out of memory errors (check heap size, memory leaks)

### Monitoring Dashboards
- ❌ Create CloudWatch dashboard: Overview
  - ❌ ECS CPU utilization, memory utilization, task count
  - ❌ ALB request count, target response time, 5xx error rate
  - ❌ RDS CPU utilization, IOPS, connections
  - ❌ Lambda invocations, errors, duration
- ❌ Create CloudWatch dashboard: Business Metrics
  - ❌ Applications created (counter)
  - ❌ Applications submitted (counter)
  - ❌ Verifications completed (success vs failure)
  - ❌ Approval rate (automatic vs manual)
  - ❌ Average processing time (submission to decision)
- ❌ Set up Grafana dashboard (optional, if using Prometheus)

### Alerting Configuration
- ❌ Test all CloudWatch alarms (manually trigger thresholds)
- ❌ Verify alert notifications received (email, Slack, PagerDuty)
- ❌ Define on-call rotation (if 24/7 support required)
- ❌ Document escalation procedures (who to contact for what)

### Disaster Recovery Plan
- ❌ Document RTO (Recovery Time Objective): 4 hours
- ❌ Document RPO (Recovery Point Objective): 1 hour (based on RDS backup frequency)
- ❌ Document backup procedures:
  - ❌ RDS automated backups (daily, 30 days retention for prod)
  - ❌ S3 versioning (recover deleted files)
  - ❌ Database snapshots before major changes
- ❌ Document restore procedures:
  - ❌ How to restore RDS from snapshot
  - ❌ How to restore S3 objects from version history
  - ❌ How to restore Terraform state from S3 versioning
- ❌ Test disaster recovery annually (restore from backup in staging)

### Cost Monitoring
- ❌ Set up AWS Cost Explorer tags (Environment, Project)
- ❌ Create monthly cost report by environment
- ❌ Set up AWS Budgets:
  - ❌ Dev: $50/month alert
  - ❌ Staging: $200/month alert
  - ❌ Prod: $1000/month alert
- ❌ Review costs monthly (optimize expensive resources)

### Security Hardening Checklist
- ❌ Enable MFA for all AWS accounts
- ❌ Enable CloudTrail for audit logging (all API calls)
- ❌ Enable GuardDuty for threat detection
- ❌ Enable AWS Config for compliance monitoring
- ❌ Restrict IAM permissions (principle of least privilege)
- ❌ Rotate access keys and secrets quarterly
- ❌ Enable S3 bucket logging
- ❌ Enable VPC Flow Logs
- ❌ Review security groups (no 0.0.0.0/0 except ALB)
- ❌ Enable WAF (if not already in Terraform)
- ❌ Set up security scanning in CI (SAST, DAST, dependency check)

### Compliance Documentation
- ❌ Create COMPLIANCE.md
- ❌ Document FICA requirements met (5-year retention, audit trail, consent)
- ❌ Document POPIA requirements met (data residency, encryption, right-to-be-forgotten)
- ❌ Document security controls (encryption, access control, monitoring)
- ❌ Document data retention and deletion policies
- ❌ Document consent management procedures
- ❌ Document breach notification procedures (within 72 hours of discovery)

### Developer Onboarding Guide
- ✅ Create ONBOARDING.md for new developers
- ✅ Prerequisites: Java 21, Docker, Git, AWS CLI, Terraform
- ✅ How to clone repository
- ✅ How to set up local environment (Docker Compose)
- ✅ How to run tests
- ✅ How to run application locally
- ❌ How to access staging environment
- ✅ How to deploy code (git workflow, PR process)
- ❌ How to access logs and metrics
- ❌ Who to ask for help (team structure)

### API Documentation
- ❌ Swagger UI available at /swagger-ui.html (already done in Phase 9)
- ❌ Create API_GUIDE.md (higher-level documentation)
  - ❌ Overview of API resources (/applications, /documents)
  - ❌ Authentication guide (how to get JWT token)
  - ❌ Rate limiting guide (limits, headers)
  - ❌ Error handling guide (error codes, retry logic)
  - ❌ Versioning policy (deprecation timeline)
  - ❌ Pagination guide (cursor vs offset)
  - ❌ Filtering and sorting guide
- ❌ Share API documentation with frontend team

### Architecture Documentation
- ❌ Update ARCHITECTURE.md with final architecture
- ❌ Create C4 model diagrams:
  - ❌ Context diagram (system and external actors)
  - ❌ Container diagram (applications, databases, services)
  - ❌ Component diagram (internal structure of backend)
- ❌ Create sequence diagrams for key flows:
  - ❌ Application submission flow
  - ❌ Document verification flow
  - ❌ Manual review flow
  - ❌ Approval flow
- ❌ Document design decisions in ADRs (one per major decision)

### Changelog
- ❌ Update CHANGELOG.md with all phases completed
- ❌ Follow Keep a Changelog format
- ❌ Categorize changes: Added, Changed, Deprecated, Removed, Fixed, Security

### Verification - Phase 18
- ❌ Runbook covers all operational procedures
- ❌ Troubleshooting guide covers common issues
- ❌ All dashboards created and displaying metrics
- ❌ All alarms tested and notifications working
- ❌ Disaster recovery plan documented and tested
- ❌ Cost monitoring set up and alerts configured
- ❌ Security hardening checklist completed
- ❌ Compliance documentation complete
- ❌ Developer onboarding guide complete
- ❌ API documentation complete and shared
- ❌ Architecture documentation complete with diagrams
- ❌ Changelog up to date

---

## Phase 19: Domain-Specific Extension Points & Patterns 🔴 POST-REQ
**Goal: Establish patterns and hooks for domain-specific logic WITHOUT implementing business rules**

**⚠️ CRITICAL:** This phase creates PATTERNS and EXTENSION POINTS, NOT business logic (needs requirements!).
Actual business rules (SA ID validation, FICA risk scoring) will be implemented AFTER requirements gathering.

> **🟡 YAGNI WARNING:** Many items in this phase risk over-engineering. Jakarta Validation (already in place) handles 
> the validator framework. Spring's `@Scheduled` handles scheduling. Spring's `MessageSource` handles i18n.
> Only create custom frameworks when Spring's built-in mechanisms prove insufficient — which we won't know until 
> Day 1 requirements. Items below marked **⚠️ YAGNI RISK** should be scrutinized before implementation.
>
> **What ALREADY exists that covers this ground:**
> - 4 custom Jakarta validators (SaIdNumber, SaPhoneNumber, Base64Image, DocumentReference)
> - 3 validation groups (CreateGroup, UpdateGroup, ConsentGroup)
> - ValidationMessages.properties with extensible message keys
> - AwsSecretsManagerAdapter with configurable secret paths
> - Structured JSON logging with PII masking
>
> **Recommended approach:** Implement simple extension points only when concrete requirements demand them.

### Value Object Validation Framework — ⚠️ YAGNI RISK
> Jakarta Validation + custom constraint annotations already cover this. A separate framework
> adds abstraction for abstraction's sake. Revisit only if Jakarta Validation proves insufficient.
- ❌ Create ValueObjectValidator<T> interface
  - ❌ validate(T value) → ValidationResult
  - ❌ canValidate(Class<?> type) → boolean
- ❌ Create ValidationResult value object (valid, errors, warnings)
- ❌ Create ValidationError value object (field, code, message)
- ❌ Create ValidatorRegistry (register validators by type)
- ❌ Create CompositeValidator (chain multiple validators)
- ❌ Document how to add domain-specific validators (ADR)
- ❌ Create example: EmailValidator (shows the pattern, not domain-specific)
- ❌ Note: SA ID, phone number validators are business logic - create slots, not implementations

### Domain-Specific Configuration Framework — ⚠️ YAGNI RISK
> Spring's @ConfigurationProperties + @Profile already handles this. AwsProperties record
> proves the pattern. Add more @ConfigurationProperties classes when needed, not a framework.
- ❌ Create DomainConfigurationLoader interface
  - ❌ load(String domain) → DomainConfig
  - ❌ supports(String domain) → boolean
- ❌ Create DomainConfig base class (override in subclasses)
- ❌ Create examples of what can be configured:
  - ❌ Validation rules (min/max lengths, formats, regex patterns)
  - ❌ Business calendars (holidays, business days)
  - ❌ Currency settings (code, precision, formatting)
  - ❌ Locale settings (timezone, language, date formats)
- ❌ Load configuration from YAML/properties files
- ❌ Support environment-specific overrides
- ❌ Document configuration structure and extension points
- ❌ Note: Actual SA banking config will be added post-requirements

### Internationalization (i18n) Framework — 🟢 CAN TEMPLATE NOW (Spring MessageSource)
> Spring's built-in MessageSource + Accept-Language handling covers this.
> ValidationMessages.properties already establishes the pattern.
- ❌ Add Spring MessageSource configuration
- ❌ Create message bundle structure (messages_${locale}.properties)
- ❌ Support Accept-Language header in API
- ❌ Create MessageResolver utility
- ❌ Create LocaleProvider interface (abstraction for locale detection)
- ❌ Document how to add translations for new domains
- ❌ Create example messages (not domain-specific):
  - ❌ validation.required=Field {0} is required
  - ❌ validation.invalid=Invalid value for {0}
  - ❌ validation.format=Field {0} must match format {1}
- ❌ Note: Actual translations for SA banking added post-requirements

### Currency & Money Handling Framework — ⚠️ YAGNI RISK
> Only needed when actual financial transactions are in scope.
> If Day 1 reveals fee handling, add JSR-354 then. Don't build a framework speculatively.
- ❌ Add JSR-354 Money API dependency (org.javamoney:moneta)
- ❌ Create Money value object wrapper (currency-agnostic)
- ❌ ALWAYS use BigDecimal for monetary values (document why)
- ❌ Create MoneyFormatter interface (format by locale/currency)
- ❌ Create MoneyCalculator utility (addition, subtraction, multiplication, division)
- ❌ Store amounts in smallest currency unit (cents, pence, etc.) in database
- ❌ Document precision handling and rounding strategies
- ❌ Create currency configuration:
  - ❌ Currency code (ISO 4217)
  - ❌ Decimal places (2 for most, 0 for JPY, 3 for KWD)
  - ❌ Display format pattern
- ❌ Note: ZAR-specific formatting is business logic, add post-requirements

### Timezone Handling Framework — ⚠️ YAGNI RISK
> Java 21's java.time API handles this natively. UTC storage is already standard.
> A custom framework adds maintenance burden for negligible value.
- ❌ Configure default timezone (set via configuration, not hardcoded)
- ❌ ALWAYS store timestamps in UTC in database (document why)
- ❌ Create TimezoneConverter utility
- ❌ Create DateTimeFormatter by locale
- ❌ Support multiple timezone configurations:
  - ❌ Server timezone (for logs, system operations)
  - ❌ Business timezone (for business day calculations)
  - ❌ User timezone (for API responses, if applicable)
- ❌ Document timezone handling strategy (ADR)
- ❌ Note: SAST/Africa/Johannesburg is business config, not scaffolding

### Business Calendar Framework — 🔴 POST-REQ + ⚠️ YAGNI RISK
> Only needed if business rules involve SLA calculations on business days.
> Unknown until Day 1. If needed, a simple holiday list + utility method suffices.
- ❌ Create BusinessCalendar interface
  - ❌ isBusinessDay(date) → boolean
  - ❌ addBusinessDays(date, days) → date
  - ❌ businessDaysBetween(start, end) → int
  - ❌ getHolidays(year) → List<LocalDate>
- ❌ Create BusinessCalendarFactory
- ❌ Load holiday configuration from external source:
  - ❌ Database table (holidays: date, name, region)
  - ❌ YAML file (holidays.yml with lists per region)
  - ❌ External API (if available)
- ❌ Support multiple calendar regions (SA, US, UK, etc.)
- ❌ Create calendar configuration loader
- ❌ Document how to configure holidays for new regions
- ❌ Note: SA-specific holidays are business config, add post-requirements

### Domain-Specific Validator Registration — ⚠️ YAGNI RISK
> Jakarta Validation's auto-discovery (via META-INF/services or Spring component scanning)
> already handles this. Custom validator registration adds unnecessary complexity.
- ❌ Create @DomainValidator annotation
- ❌ Create ValidatorScanner (finds and registers annotated validators)
- ❌ Create validator lifecycle (initialize, validate, cleanup)
- ❌ Support validator dependencies (validator A depends on validator B)
- ❌ Create validator ordering (some validators must run before others)
- ❌ Document validator registration and discovery
- ❌ Create slots for domain-specific validators:
  - ❌ IdentifierValidator slot (for SA ID, passport, tax number, etc.)
  - ❌ PhoneNumberValidator slot (for regional phone formats)
  - ❌ AddressValidator slot (for regional address formats)
- ❌ Note: Implementations added post-requirements, only slots now

### Compliance Extension Points
- ❌ Create ComplianceChecker interface
  - ❌ check(ComplianceContext context) → ComplianceResult
  - ❌ getRequirements() → List<ComplianceRequirement>
- ❌ Create ComplianceContext base class (override per domain)
- ❌ Create ComplianceResult value object (passed, failed, warnings, reasons)
- ❌ Create ComplianceRequirement value object (type, description, mandatory)
- ❌ Create ComplianceRegistry (register checkers by region/regulation)
- ❌ Document compliance extension strategy
- ❌ Create compliance hooks:
  - ❌ Pre-submission compliance check
  - ❌ Post-verification compliance check
  - ❌ Periodic compliance audit
- ❌ Note: FICA/POPIA specific rules are business logic, create hooks only

### Risk Assessment Framework — 🔴 POST-REQ + ⚠️ YAGNI RISK
> Risk scoring is deeply business-specific. Building a generic framework before
> understanding actual risk factors is premature abstraction.
- ❌ Create RiskAssessor interface
  - ❌ assess(RiskContext context) → RiskScore
  - ❌ getFactors() → List<RiskFactor>
- ❌ Create RiskScore value object (score, level, factors, reasons)
- ❌ Create RiskLevel enum (configurable levels: LOW, MEDIUM, HIGH, CRITICAL)
- ❌ Create RiskFactor value object (name, weight, value, contribution)
- ❌ Create RiskAssessorFactory
- ❌ Support multiple risk models:
  - ❌ Rule-based (if-then rules)
  - ❌ Score-based (weighted factors)
  - ❌ ML-based (model predictions) - hook only
- ❌ Load risk configuration from external source
- ❌ Document risk assessment extension strategy
- ❌ Note: FICA risk factors are business logic, create framework only

### Reporting Framework (Regulatory Compliance) — 🔴 POST-REQ + ⚠️ YAGNI RISK
> Regulatory report formats are entirely business-specific.
> Unknown until compliance requirements are gathered on Day 1.
- ❌ Create ReportGenerator interface
  - ❌ generate(ReportRequest request) → Report
  - ❌ getReportType() → ReportType
  - ❌ getSupportedFormats() → List<Format> (PDF, CSV, XML)
- ❌ Create Report value object (data, format, generatedAt, metadata)
- ❌ Create ReportScheduler (cron-based scheduled reports)
- ❌ Create ReportRepository (store generated reports)
- ❌ Support report templates (configurable structure)
- ❌ Create report delivery mechanisms:
  - ❌ Store in S3 (secure storage)
  - ❌ Send via email (if required)
  - ❌ Upload to regulatory portal (API integration hook)
- ❌ Document reporting extension strategy
- ❌ Note: SARB/regulatory reports are business requirements, create hooks only

### Domain Service Patterns
- ❌ Create DomainService marker interface
- ❌ Document when to use domain services (operations that don't belong to entities)
- ❌ Create examples of domain service patterns:
  - ❌ IdentityVerificationService (pattern, not implementation)
  - ❌ RiskCalculationService (pattern, not implementation)
  - ❌ ComplianceCheckService (pattern, not implementation)
- ❌ Document domain service vs application service distinction
- ❌ Create domain service registration/discovery mechanism

### Specification Pattern (For Complex Queries) — ⚠️ YAGNI RISK
> Spring Data JPA's Specification<T> interface already exists.
> Don't reinvent it. Use Spring Data's when complex queries emerge post-Day 1.
- ❌ Create Specification<T> interface
  - ❌ isSatisfiedBy(T entity) → boolean
  - ❌ and(Specification<T> other) → Specification<T>
  - ❌ or(Specification<T> other) → Specification<T>
  - ❌ not() → Specification<T>
- ❌ Create JPA implementation (toPredicate for CriteriaQuery)
- ❌ Create in-memory implementation (for testing)
- ❌ Document specification pattern usage
- ❌ Create example specifications (not business-specific)
- ❌ Note: Business-specific specifications added post-requirements

### Factory Pattern (For Complex Object Creation)
- ❌ Document factory pattern usage in DDD
- ❌ Create AggregateFactory interface
- ❌ Create ValueObjectFactory interface
- ❌ Create examples showing when factories are needed:
  - ❌ Complex construction logic
  - ❌ Multiple variations of objects
  - ❌ Integration with external systems
- ❌ Document factory registration and discovery
- ❌ Note: Business-specific factories added post-requirements

### Verification - Phase 19
- ❌ Validator framework works (can register and execute validators)
- ❌ Validation results propagate correctly
- ❌ Domain configuration loads from files
- ❌ i18n framework supports multiple locales
- ❌ Currency handling framework works (BigDecimal, no precision loss)
- ❌ Timezone conversion framework works
- ❌ Business calendar framework supports multiple regions
- ❌ Compliance checker hooks in place
- ❌ Risk assessment framework extensible
- ❌ Reporting framework generates reports
- ❌ Specification pattern works (and, or, not)
- ❌ Factory patterns documented
- ❌ All extension points documented with examples
- ❌ **NO business logic implemented** (only patterns and hooks)

---

## Phase 20: Performance Optimization & Final Polish 🔴 POST-REQ
**Goal: Optimize performance, polish rough edges, prepare for production (needs real data!)**

### Database Performance Optimization
- ❌ Add database indexes on frequently queried columns:
  - ❌ applications.status
  - ❌ applications.applicant_email (unique index)
  - ❌ applications.created_at
  - ❌ applications.applicant_id_number (unique index)
  - ❌ documents.application_id + document_type (compound index)
  - ❌ audit_events.table_name + record_id (compound index)
  - ❌ audit_events.user_id
- ❌ Analyze slow queries (pg_stat_statements extension)
- ❌ Optimize N+1 queries (use @EntityGraph OR JOIN FETCH)
- ❌ Add query hints for complex queries
- ❌ Consider materialized views for reporting (if needed)
- ❌ Vacuum and analyze database regularly (automatic in RDS)

### API Response Time Optimization
- ❌ Add caching for reference data (Redis):
  - ❌ Public holidays list (TTL: 1 day)
  - ❌ Configuration settings (TTL: 1 hour)
  - ❌ User permissions (TTL: 5 minutes)
- ❌ Add HTTP caching headers (ETag, Last-Modified) for GET requests
- ❌ Compress responses (Gzip) - enable in Spring Boot
- ❌ Paginate list endpoints (limit max page size to 100)
- ❌ Add response field filtering (sparse fieldsets) if needed
- ❌ Implement GraphQL for flexible queries (optional, if frontend needs)

### Virtual Thread Verification
- ❌ Run load test with 1000 concurrent requests
- ❌ Verify virtual threads used (thread dump shows VirtualThread entries)
- ❌ Verify connection pool not exhausted
- ❌ Verify no performance degradation vs platform threads
- ❌ Benchmark key operations (application creation, document upload, verification)

### Image Processing Optimization
- ❌ Resize large images before processing (max 4096x4096)
- ❌ Convert to JPEG if PNG (smaller size)
- ❌ Compress images (85% quality, acceptable for verification)
- ❌ Generate thumbnails for list views (200x200)
- ❌ Process images asynchronously (don't block upload response)
- ❌ Consider Lambda for image processing (autoscaling, cost-effective)

### Circuit Breaker Tuning
- ❌ Review circuit breaker thresholds (failure rate, wait duration)
- ❌ Test circuit breaker behavior under load
- ❌ Monitor circuit breaker state transitions
- ❌ Adjust thresholds based on real-world data

### Rate Limiting Tuning
- ❌ Test rate limiting under load
- ❌ Adjust limits based on real usage patterns
- ❌ Add burst capacity (allow short spikes)
- ❌ Monitor rate limit rejections

### Security Headers
- ❌ Verify all security headers present in responses (test with curl)
- ❌ Add custom security headers if needed
- ❌ Test HTTPS enforcement (HTTP redirects)
- ❌ Test CORS (preflight, credentials)

### Error Messages Review
- ❌ Review all error messages for user-friendliness
- ❌ Ensure no stack traces or internal details exposed
- ❌ Ensure errors are actionable (tell user what to fix)
- ❌ Test all error scenarios (invalid input, authentication failures, etc.)

### API Documentation Review
- ❌ Review Swagger UI for completeness
- ❌ Add examples to all request/response schemas
- ❌ Add descriptions to all endpoints
- ❌ Test API documentation with sample requests

### Code Review & Cleanup
- ❌ Remove commented-out code
- ❌ Remove unused imports
- ❌ Remove unused methods/classes
- ❌ Ensure consistent code style (run formatter)
- ❌ Remove TODOs (complete OR create tickets)
- ❌ Add missing Javadoc for public APIs
- ❌ Review and simplify complex methods (cyclomatic complexity <15)

### Dependency Audit
- ❌ Review all dependencies (remove unused)
- ❌ Update dependencies to latest stable versions
- ❌ Check for security vulnerabilities (./mvnw dependency-check OR Snyk)
- ❌ Check for license compliance (no GPL dependencies)

### Final Testing
- ❌ Run full test suite (unit + integration + architecture)
- ❌ Run load tests (sustained load, spike test)
- ❌ Run soak test (24-hour constant load)
- ❌ Test deployment to staging
- ❌ Test rollback in staging
- ❌ Run end-to-end smoke tests
- ❌ Test disaster recovery (restore from backup)

### Documentation Review
- ❌ Review README.md (accurate and up-to-date)
- ❌ Review ARCHITECTURE.md (all diagrams correct)
- ❌ Review API_GUIDE.md (examples work)
- ❌ Review RUNBOOK.md (procedures tested)
- ❌ Review TROUBLESHOOTING.md (covers common issues)
- ❌ Review CONTRIBUTING.md (clear for new developers)
- ❌ Review CHANGELOG.md (all changes documented)

### Handover Preparation
- ❌ Schedule demo with product owner
- ❌ Schedule knowledge transfer with team
- ❌ Prepare handover document (what's done, what's next)
- ❌ Prepare backlog of remaining work (business logic, integrations)
- ❌ Document open questions for requirements gathering
- ❌ Document known limitations and technical debt
- ❌ Create onboarding checklist for new developers

### Verification - Phase 20
- ❌ Load test shows target performance met (10k apps/day, <200ms p95)
- ❌ All database queries optimized (no N+1, indexes used)
- ❌ Cache hit rate >80% for reference data
- ❌ Virtual threads perform as expected (10x throughput over platform threads)
- ❌ Circuit breakers and rate limiters tuned
- ❌ All error messages user-friendly
- ❌ API documentation complete and accurate
- ❌ Code clean (no unused code, consistent style)
- ❌ All dependencies up-to-date and secure
- ❌ Full test suite passes in <5 minutes
- ❌ Deployment and rollback tested successfully
- ❌ All documentation reviewed and accurate
- ❌ Handover document prepared

---

## Completion Criteria

### Definition of Done

✅ **All 20 phases completed**

✅ **Code Quality:**
- Code coverage >80% for new code
- Zero critical/high security vulnerabilities
- Cyclomatic complexity <15
- Architecture tests pass (module boundaries enforced)

✅ **Infrastructure:**
- Terraform provisions all environments (dev, staging, prod)
- Docker Compose runs full stack locally
- CI/CD pipeline deploys to all environments
- All services healthy (health checks pass)

✅ **Testing:**
- Unit tests pass (<30 seconds)
- Integration tests pass (<2 minutes)
- Load tests show performance targets met
- Architecture tests enforce boundaries

✅ **Documentation:**
- README, ARCHITECTURE, API docs complete
- Runbooks, troubleshooting guides prepared
- ADRs document key decisions
- Developer onboarding guide complete

✅ **Security & Compliance:**
- FICA/POPIA compliance infrastructure in place
- Encryption at rest and in transit
- Audit logging for all sensitive operations
- Data residency enforced (Cape Town region)

✅ **Observability:**
- Structured logging with correlation IDs
- Metrics exposed (business + technical)
- Distributed tracing enabled
- Dashboards and alerts configured

✅ **Operational Readiness:**
- Deployment procedures tested
- Rollback procedures tested
- Disaster recovery plan tested
- Cost monitoring configured

---

## What You Have After Completion

**A production-ready backend scaffolding** with:

✅ Modern architecture (hexagonal/clean architecture with DDD)
✅ Flexible abstractions (can adapt to real requirements)
✅ South African banking compliance (FICA, POPIA)
✅ Photo verification infrastructure (solves fridge photo problem)
✅ Java 21 virtual threads (10x I/O performance)
✅ AWS infrastructure (Terraform-managed)
✅ CI/CD pipeline (automated testing and deployment)
✅ Comprehensive testing (unit, integration, load, architecture)
✅ Production observability (logging, metrics, tracing, alerts)
✅ Team coordination (API contracts, mock server, git workflow)
✅ Natural code style (not AI-generated looking)

---

## What You DON'T Have Yet (By Design)

❌ Business logic (too early, requirements gathering needed)
❌ Actual workflow implementation (depends on business rules)
❌ Frontend integration (separate team building React.js or React Native mobile app)
❌ Real DHA integration (port + mock exist, actual API contract unknown)
❌ Real CIF integration (port + mock exist, protocol unknown: REST/SOAP/DB)
❌ Performance tuning (need real traffic patterns)
❌ User acceptance testing (need real users)

---

## Next Steps (Post-Scaffolding)

**Week 1 at Acmebank:**
1. Requirements gathering with product owner
2. API contract review with mobile team (React.js/React Native)
3. DHA API discovery (request/response shape, auth, SLAs, documentation)
4. CIF integration discovery (protocol, API contract, existing SDKs)
5. Clarify: which Acmebank divisions want to subscribe to onboarding events?
6. Refine domain model based on actual business rules

**Weeks 2-4:**
7. Implement DHA async integration (real adapter for SNS→SQS pattern)
8. Implement CIF integration (real adapter once protocol known)
9. Implement business logic (workflow, approval rules)
10. User acceptance testing
11. Performance tuning

**Month 2-6:**
9. Feature development based on backlog
10. Production deployment
11. Monitoring and optimization
12. Support and maintenance

---

## Estimated Effort

**Total: ~120-160 hours (3-4 weeks full-time)**

**Breakdown by phase:**
- Phase 0: 4 hours (team setup)
- Phase 1: 4 hours (project foundation)
- Phase 2: 6 hours (database layer)
- Phase 3: 4 hours (virtual threads)
- Phase 4: 4 hours (exception handling)
- Phase 5: 8 hours (security)
- Phase 6: 12 hours (document storage + image validation)
- Phase 7: 10 hours (biometric verification)
- Phase 8: 8 hours (core banking integration)
- Phase 9: 10 hours (API layer)
- Phase 10: 12 hours (event infrastructure)
- Phase 11: 12 hours (workflow orchestration)
- Phase 12: 10 hours (compliance & audit)
- Phase 13: 8 hours (observability)
- Phase 14: 8 hours (testing infrastructure)
- Phase 15: 6 hours (local dev environment)
- Phase 16: 12 hours (infrastructure as code)
- Phase 17: 8 hours (CI/CD pipeline)
- Phase 18: 6 hours (operations & documentation)
- Phase 19: 6 hours (SA banking specifics)
- Phase 20: 4 hours (performance optimization)

**Note:** This is scaffolding only. Business logic implementation will add significant time based on actual requirements.

---

## Risk Mitigation

**Risks:**
1. Requirements change significantly (mitigation: flexible abstractions)
2. Core banking integration complex (mitigation: ACL pattern, mock adapter)
3. Performance issues (mitigation: virtual threads, load testing, monitoring)
4. Security vulnerabilities (mitigation: security scanning, code review)
5. Compliance issues (mitigation: built-in from day 1, legal review)

---

## Success Metrics

**Technical:**
- Application starts in <30 seconds
- API response time p95 <200ms
- Load test: 10,000 applications/day sustained
- Test suite runs in <5 minutes
- Zero critical security vulnerabilities
- Code coverage >80%

**Business:**
- Photo validation rejects invalid images (fridge photos)
- FICA compliance verified by legal
- POPIA compliance verified by legal
- Frontend team can develop against API mock
- Team can deploy to production in <10 minutes

---

## Final Notes

This checklist represents a **comprehensive, production-ready backend scaffolding** for a banking customer onboarding system. It balances:

- **Thoroughness** (covers all aspects of production readiness)
- **Pragmatism** (focuses on what's buildable without requirements)
- **Flexibility** (abstractions allow adaptation to real requirements)
- **Quality** (comprehensive testing, security, compliance)
- **Team Coordination** (API contracts, documentation, workflow)

**The goal:** Walk into Acmebank on Day 1 with a solid foundation that demonstrates technical competence, architectural thinking, and readiness to deliver production software. The scaffolding allows rapid feature development once requirements are clear, while maintaining quality and compliance throughout.
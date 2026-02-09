# Phase 0.5: Bounded Context Structure (DDD Foundation)

**Goal: Define bounded context architecture BEFORE implementation**

**⚠️ CRITICAL:** This phase establishes strategic DDD structure. Complete AFTER Day 1 requirements gathering, BEFORE Phase 1 implementation.

---

## Bounded Context Identification

- [ ] Create `docs/bounded-contexts.md` to document all contexts
- [ ] Schedule workshop with domain experts (product, compliance, business analysts)
- [ ] Identify bounded contexts using these heuristics:
  - [ ] Business capability boundaries (what does each part of the business do?)
  - [ ] Team organization (which teams own which parts?)
  - [ ] Language boundaries (where does terminology change?)
  - [ ] Change frequency (what changes together?)

### Initial Bounded Context Candidates (Validate on Day 1!)

- [ ] **Identity & Access Context**
  - Responsibility: User authentication, authorization, roles, permissions
  - Key entities: User, Role, Permission, Session
  - Domain experts: Security team, IT team

- [ ] **Customer Onboarding Context**
  - Responsibility: KYC, registration, document upload, identity verification, FICA compliance
  - Key entities: Applicant, OnboardingApplication, VerificationResult, RiskAssessment
  - Domain experts: Onboarding team, compliance team, business analysts
  - **NOTE:** This is likely your primary context!

- [ ] **Document Management Context**
  - Responsibility: Document storage, retrieval, lifecycle management, retention policies
  - Key entities: Document, DocumentMetadata, RetentionPolicy, DocumentVersion
  - Domain experts: Compliance team, operations team

- [ ] **Compliance & Audit Context**
  - Responsibility: FICA checks, POPIA compliance, audit logging, consent management, risk scoring
  - Key entities: ComplianceCheck, AuditLog, ConsentRecord, RiskScore
  - Domain experts: Compliance team, legal team, auditors

- [ ] **Notification Context**
  - Responsibility: SMS, email, push notifications, communication templates
  - Key entities: Notification, NotificationTemplate, DeliveryStatus
  - Domain experts: Communications team, operations team

- [ ] **Account Management Context** (If in scope - validate Day 1!)
  - Responsibility: Bank account creation, transactions, balance inquiries
  - Key entities: Account, Transaction, Balance
  - Domain experts: Banking operations team, product team

- [ ] Document why these bounded contexts (not others)
- [ ] Document context responsibilities (one paragraph per context)
- [ ] **Validate with team on Day 1:** Are these the right contexts for Acmebank's requirements?

---

## Context Map Creation

**Context Map:** Diagram showing relationships between bounded contexts

- [ ] Choose context map tool:
  - [ ] Mermaid diagram (in docs/context-map.md)
  - [ ] Draw.io / Lucidchart (more visual)
  - [ ] C4 model Context diagram
  - [ ] Simple ASCII art (low-tech, works!)

- [ ] Create `docs/context-map.md`

- [ ] For each context relationship, define:
  - [ ] **Relationship type** (see below)
  - [ ] **Integration mechanism** (domain events, REST API, messaging)
  - [ ] **Data flow direction** (upstream → downstream)

### Context Relationship Types (Pick One Per Relationship)

- [ ] **Partnership:** Two contexts collaborate, shared ownership, bidirectional
  - Example: Onboarding ↔ Compliance (close collaboration)
  - Integration: Domain events (bidirectional), possibly shared kernel

- [ ] **Customer/Supplier:** One context (upstream/supplier) provides services to another (downstream/customer)
  - Example: Document Management → Customer Onboarding (onboarding uses documents)
  - Integration: REST API or domain events (unidirectional)

- [ ] **Conformist:** Downstream context conforms to upstream model (no translation)
  - Example: Notification ← Onboarding (notifications just send what onboarding gives)
  - Integration: Direct model usage (only if upstream model is good!)
  - Risk: Upstream changes break downstream

- [ ] **Anti-Corruption Layer (ACL):** Downstream translates upstream model to protect domain
  - Example: Onboarding → AWS Rekognition (external system)
  - Integration: ACL interface in domain, implementation in infrastructure
  - Benefit: Domain protected from external changes

- [ ] **Separate Ways:** No integration, contexts are independent
  - Example: Notification and Compliance (no direct relationship)
  - Integration: None

- [ ] **Shared Kernel:** Shared code between contexts (small, carefully managed)
  - Example: Shared value objects (Money, Address, PhoneNumber)
  - Risk: High coordination cost, only use if absolutely necessary
  - Alternative: Duplicate small code vs share (duplication is cheaper!)

### Example Context Map (Mermaid)

```mermaid
graph td
    Onboarding[Customer Onboarding Context]
    Document[Document Management Context]
    Compliance[Compliance & Audit Context]
    Notification[Notification Context]
    Identity[Identity & Access Context]
    AWS[AWS Rekognition - External]

    Onboarding -->|Customer/Supplier<br/>Domain Events| Document
    Onboarding -->|Partnership<br/>Domain Events| Compliance
    Onboarding -->|Customer/Supplier<br/>Domain Events| Notification
    Onboarding -->|ACL<br/>REST API| AWS
    Identity -->|Customer/Supplier<br/>JWT| Onboarding
```

- [ ] Create actual context map (update with real contexts from Day 1)
- [ ] Review context map with team (does everyone agree?)
- [ ] Update context map as contexts evolve (living document)

---

## Integration Patterns Between Contexts

- [ ] **Primary integration: Domain Events** (preferred, loose coupling)
  - Publisher: Publishes event to SNS/SQS
  - Subscriber: Consumes event asynchronously
  - Example: `CustomerRegisteredEvent` published by Onboarding → Compliance subscribes

- [ ] **Secondary integration: REST API** (synchronous, tight coupling, use sparingly)
  - Upstream context exposes API
  - Downstream context calls API
  - Example: Onboarding calls Document Management to upload document
  - Risk: Synchronous call = performance bottleneck, failure coupling

- [ ] **NEVER: Direct database access** (breaks encapsulation, creates hidden coupling)
  - Onboarding context reads from Compliance context's database = ❌ WRONG!
  - Each context owns its own database schema
  - Integration via events/APIs only

- [ ] Document integration decision (ADR):
  ```
  ADR: Context Integration Strategy
  
  Decision: Domain events for all context-to-context integration
  
  Context:
  - Loose coupling preferred (contexts evolve independently)
  - Asynchronous OK (eventual consistency acceptable for onboarding)
  - System resilience (if one context down, others continue)
  
  Pattern:
  1. Publisher publishes event to SNS topic
  2. Subscribers listen to SQS queue (filtered by event type)
  3. Each context processes events in own transaction
  
  Exceptions (REST API allowed):
  - Real-time queries (rare: "Is this user authenticated?")
  - External systems (AWS Rekognition, third-party APIs)
  
  Never:
  - Direct database access between contexts
  - Shared database tables between contexts
  ```

---

## Bounded Context Module Structure

**Decision:** One bounded context = multiple Maven/Gradle modules

### Module Structure Per Context

```
project-root/
├── onboarding-context/
│   ├── onboarding-domain/          ← Pure domain logic, NO Spring
│   │   ├── src/main/java/
│   │   │   └── com/acmebank/onboarding/domain/
│   │   │       ├── model/          ← Aggregates, entities, value objects
│   │   │       ├── event/          ← Domain events
│   │   │       ├── repository/     ← Repository interfaces (ports)
│   │   │       ├── service/        ← Domain services
│   │   │       └── exception/      ← Domain exceptions
│   │   └── pom.xml                 ← NO Spring dependencies!
│   │
│   ├── onboarding-application/     ← Use cases, commands, queries
│   │   ├── src/main/java/
│   │   │   └── com/acmebank/onboarding/application/
│   │   │       ├── command/        ← Command handlers (write operations)
│   │   │       ├── query/          ← Query handlers (read operations)
│   │   │       ├── dto/            ← Data transfer objects
│   │   │       └── mapper/         ← Domain ↔ DTO mappers
│   │   └── pom.xml                 ← Depends on: onboarding-domain
│   │
│   ├── onboarding-infrastructure/  ← Framework, database, external APIs
│   │   ├── src/main/java/
│   │   │   └── com/acmebank/onboarding/infrastructure/
│   │   │       ├── persistence/    ← JPA repositories, entities
│   │   │       ├── messaging/      ← SNS/SQS event publishers/subscribers
│   │   │       ├── rest/           ← REST controllers
│   │   │       ├── config/         ← Spring configuration
│   │   │       └── adapter/        ← Anti-corruption layers (ACL)
│   │   └── pom.xml                 ← Depends on: onboarding-domain, onboarding-application, Spring Boot
│   │
│   └── onboarding-boot/            ← Spring Boot application entry point
│       ├── src/main/java/
│       │   └── OnboardingApplication.java  ← @SpringBootApplication
│       ├── src/main/resources/
│       │   ├── application.yml     ← Configuration
│       │   └── db/migration/       ← Flyway migrations
│       └── pom.xml                 ← Depends on: onboarding-infrastructure
│
├── document-context/               ← Same structure
│   ├── document-domain/
│   ├── document-application/
│   ├── document-infrastructure/
│   └── document-boot/
│
├── compliance-context/             ← Same structure
│   ├── compliance-domain/
│   ├── compliance-application/
│   ├── compliance-infrastructure/
│   └── compliance-boot/
│
├── shared-kernel/                  ← Shared code (only if absolutely necessary!)
│   └── src/main/java/
│       └── com/acmebank/shared/
│           ├── Money.java          ← Shared value objects
│           ├── Address.java
│           └── PhoneNumber.java
│
└── pom.xml                         ← Parent POM
```

### Module Creation Tasks

- [ ] Update Phase 1 task: Create multi-module structure for bounded contexts
- [ ] For each bounded context:
  - [ ] Create `${context}-domain` module (pure Java, NO Spring)
  - [ ] Create `${context}-application` module (depends on domain)
  - [ ] Create `${context}-infrastructure` module (depends on domain + application + Spring)
  - [ ] Create `${context}-boot` module (depends on infrastructure, has @SpringBootApplication)

- [ ] Create `shared-kernel` module (only if needed!)
  - [ ] Document what goes in shared kernel (ADR)
  - [ ] Prefer duplication over sharing (duplication is cheaper than coordination!)
  - [ ] Only share truly cross-cutting value objects (Money, Address, PhoneNumber)

- [ ] Configure parent POM:
  - [ ] Define dependency versions centrally
  - [ ] Configure build plugins (Maven Compiler, Surefire, Failsafe)
  - [ ] Configure Spring Boot dependency management

---

## ArchUnit Rules: Enforce Bounded Context Isolation

- [ ] Create `ArchitectureTest.java` in each `${context}-infrastructure` module

### Rule 1: Bounded Contexts Are Isolated (No Direct Dependencies)

```java
@ArchTest
public static final ArchRule contexts_are_isolated =
    noClasses().that().resideInPackage("..onboarding..")
               .should().dependOnClassesThat().resideInPackage("..document..")
               .orShould().dependOnClassesThat().resideInPackage("..compliance..")
               .orShould().dependOnClassesThat().resideInPackage("..notification..")
               .because("Bounded contexts must be isolated. Use domain events for integration.");
```

### Rule 2: Domain Module Has No Framework Dependencies

```java
@ArchTest
public static final ArchRule domain_has_no_spring_dependencies =
    noClasses().that().resideInPackage("..domain..")
               .should().dependOnClassesThat().resideInPackage("org.springframework..")
               .orShould().dependOnClassesThat().resideInPackage("jakarta.persistence..")
               .because("Domain layer must be pure Java, no framework dependencies");
```

### Rule 3: Infrastructure Depends On Domain, Not Vice Versa

```java
@ArchTest
public static final ArchRule infrastructure_depends_on_domain =
    classes().that().resideInPackage("..infrastructure..")
             .should().dependOnClassesThat().resideInPackage("..domain..");

@ArchTest
public static final ArchRule domain_does_not_depend_on_infrastructure =
    noClasses().that().resideInPackage("..domain..")
               .should().dependOnClassesThat().resideInPackage("..infrastructure..")
               .because("Domain must not depend on infrastructure (hexagonal architecture)");
```

### Rule 4: Domain Events Are Published, Not Directly Consumed

```java
@ArchTest
public static final ArchRule domain_events_are_immutable =
    classes().that().resideInPackage("..domain.event..")
             .should().haveOnlyFinalFields()
             .because("Domain events are immutable facts about past (cannot change history)");
```

- [ ] Add ArchUnit rules to Phase 4 (expand existing ArchUnit section)
- [ ] Run ArchUnit tests in CI/CD pipeline (fail build if violated)

---

## Ubiquitous Language Per Bounded Context

**Ubiquitous Language:** Shared vocabulary between developers and domain experts, used in code and conversation.

### Task: Create Ubiquitous Language Glossary Per Context

- [ ] Create `docs/ubiquitous-language/` directory
- [ ] For each bounded context, create `${context}-ubiquitous-language.md`

### Example: Onboarding Context Ubiquitous Language

Create `docs/ubiquitous-language/onboarding-ubiquitous-language.md`:

```markdown
# Ubiquitous Language: Customer Onboarding Context

**Last Updated:** [Date after Day 1 workshop]
**Domain Experts:** [Names of product team, compliance team members]

---

## Terms (Alphabetical)

### Applicant
**Definition:** A person who is in the process of registering for a bank account but has not yet completed onboarding.
**Status:** Not yet a Customer.
**Related Terms:** Customer, Onboarding Application

### Biometric Verification
**Definition:** The process of comparing a live selfie against a photo ID document to confirm identity.
**Synonym:** Liveness Check, Face Verification
**Not To Be Confused With:** Document Verification (validating the ID document itself)

### Customer
**Definition:** An applicant whose onboarding process has been completed and approved.
**Status:** Applicant → Customer (state transition)
**Related Terms:** Applicant, Account Holder

### FICA (Financial Intelligence Centre Act)
**Definition:** South African law requiring financial institutions to verify customer identity and report suspicious transactions.
**Requirements:** 
- Verify identity (ID document, biometric)
- Verify address (proof of residence)
- Assess risk level
- Retain records for 5 years
**Domain Expert:** Compliance team

### KYC (Know Your Customer)
**Definition:** The process of verifying the identity of an applicant before opening an account.
**Includes:** Document upload, biometric verification, address verification, risk assessment
**Regulated By:** FICA (Financial Intelligence Centre Act)

### Liveness Check
**Definition:** Verification that a selfie is of a real person (not a photo of a photo).
**Techniques:** Blink detection, head movement, 3D depth detection
**Synonym:** Biometric Verification
**Provider:** AWS Rekognition (infrastructure detail, not domain term)

### Onboarding Application
**Definition:** The aggregate root representing an applicant's application to open a bank account.
**Lifecycle States:** Draft → Submitted → Documents Uploaded → Verified → Risk Assessed → Approved/Rejected
**Related Aggregates:** Applicant (identity), Document (uploaded files)

### PEP (Politically Exposed Person)
**Definition:** An individual who holds or has held a prominent public position (government official, politician, military officer).
**Risk:** Higher risk of corruption, money laundering, bribery.
**Impact:** Additional verification steps, manual review required.
**Source:** FICA regulation

### Proof of Residence (POR)
**Definition:** Document proving an applicant's residential address.
**Accepted Documents:** Utility bill, bank statement, municipal account, lease agreement.
**Requirements:** 
- Must be dated within last 3 months
- Must show applicant's name and address
- Must be from reputable organization

### Risk Score
**Definition:** A calculated numerical score representing compliance risk level (0-100).
**Factors:** Transaction volume, source of funds, PEP status, foreign national, occupation.
**Mapping:** 0-30 = LOW, 31-70 = MEDIUM, 71-100 = HIGH
**Impact:** High risk = manual review required

---

## State Transitions

### Onboarding Application Lifecycle

```
DRAFT
  ↓ submit()
SUBMITTED
  ↓ uploadDocuments()
DOCUMENTS_UPLOADED
  ↓ verifyIdentity()
VERIFIED
  ↓ assessRisk()
RISK_ASSESSED
  ↓ approve() or reject()
APPROVED or REJECTED
```

**Business Rules:**
- Cannot skip states (must upload documents before verifying)
- Cannot submit without required fields (name, ID number, date of birth)
- Cannot approve without risk assessment
- High risk applications must be manually reviewed before approval

---

## Synonyms (Avoid Confusion!)

**Preferred Term → Avoid These:**
- Applicant → Prospect, Lead, User, Client (be specific!)
- Customer → Client, Account Holder, Member (pick one!)
- Onboarding → Registration, Signup, Account Opening (KYC context)
- Verification → Validation, Check, Review (verification = identity confirmation)
- Risk Score → Risk Level, Risk Rating (score is numeric, level is LOW/MEDIUM/HIGH)

---

## Terms NOT in This Context (Belong to Other Contexts)

- **Account Balance** → Account Management Context
- **Transaction** → Transaction Processing Context
- **Audit Log** → Compliance & Audit Context
- **Document Retention Policy** → Document Management Context

---

## Code Examples (Ubiquitous Language in Action)

### ✅ CORRECT (Uses Ubiquitous Language)

```java
public class OnboardingApplication {
    private OnboardingStatus status;
    private Applicant applicant;
    private List<ProofOfResidence> proofOfResidenceDocuments;
    private RiskScore riskScore;
    
    public Result<Void> submit() {
        if (status != OnboardingStatus.DRAFT) {
            return Result.failure("Can only submit draft applications");
        }
        // ... business logic ...
        this.status = OnboardingStatus.SUBMITTED;
        registerEvent(new ApplicationSubmittedEvent(this.id));
        return Result.success();
    }
}
```

### ❌ WRONG (Generic Technical Terms, No Domain Language)

```java
public class Application {
    private String state;
    private User user;
    private List<File> files;
    private int score;
    
    public void changeState(String newState) {
        this.state = newState; // No validation! No business rules!
    }
}
```

---

## Domain Expert Contact

- **Product Owner:** [Name], [email]
- **Compliance Lead:** [Name], [email]
- **Business Analyst:** [Name], [email]

**Questions about ubiquitous language?** Ask domain experts, update this document!
```

### Tasks for Ubiquitous Language

- [ ] Create template above for each bounded context (after Day 1)
- [ ] Schedule workshop with domain experts to define terms (Day 1 or Week 1)
- [ ] Document synonyms (ensure team uses same terms!)
- [ ] Document state transitions (lifecycle of aggregates)
- [ ] Review code for ubiquitous language usage:
  - [ ] Class names use ubiquitous language (`OnboardingApplication`, not `Application`)
  - [ ] Method names use ubiquitous language (`submit()`, not `changeState()`)
  - [ ] Variable names use ubiquitous language (`applicant`, not `user`)
  - [ ] Comments use ubiquitous language
  - [ ] API endpoints use ubiquitous language (`/onboarding/applications`, not `/applications`)

- [ ] Update ubiquitous language document as domain evolves (living document!)
- [ ] Add task to PR checklist: "Does code use ubiquitous language?"

---

## Anti-Corruption Layer (ACL) Patterns

**Anti-Corruption Layer:** Translates external models to domain models, protecting domain from external changes.

### When to Use ACL

- [ ] Document ACL usage scenarios:
  - [ ] Integrating with external systems (AWS, third-party APIs)
  - [ ] Integrating with legacy systems (different terminology, different model)
  - [ ] Integrating with other bounded contexts (if models incompatible)

### ACL Pattern: Domain Interface + Infrastructure Adapter

#### Step 1: Define Interface in Domain Layer (Port)

```java
// onboarding-domain/src/main/java/com/acmebank/onboarding/domain/service/BiometricVerificationService.java
package com.acmebank.onboarding.domain.service;

/**
 * Domain service for biometric verification.
 * ACL: Shields domain from external verification provider (AWS Rekognition).
 */
public interface BiometricVerificationService {
    VerificationResult verifyIdentity(FaceSelfie selfie, IdDocumentPhoto idPhoto);
}

// Domain model (not AWS model!)
public record VerificationResult(
    boolean verified,
    ConfidenceScore confidence,
    List<VerificationCheck> checks
) {}

public record FaceSelfie(byte[] imageData, ImageFormat format) {}
public record IdDocumentPhoto(byte[] imageData, ImageFormat format) {}
public record ConfidenceScore(double value) {
    public ConfidenceScore {
        if (value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException("Confidence must be 0.0-1.0");
        }
    }
}
```

#### Step 2: Implement ACL in Infrastructure Layer (Adapter)

```java
// onboarding-infrastructure/src/main/java/com/acmebank/onboarding/infrastructure/adapter/AwsRekognitionBiometricVerificationService.java
package com.acmebank.onboarding.infrastructure.adapter;

import com.acmebank.onboarding.domain.service.BiometricVerificationService;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.rekognition.model.*;

@Service
public class AwsRekognitionBiometricVerificationService implements BiometricVerificationService {
    
    private final RekognitionClient rekognition;
    
    @Override
    public VerificationResult verifyIdentity(FaceSelfie selfie, IdDocumentPhoto idPhoto) {
        // Translate domain model → AWS model
        var request = CompareFacesRequest.builder()
            .sourceImage(toAwsImage(selfie))
            .targetImage(toAwsImage(idPhoto))
            .similarityThreshold(80.0f)
            .build();
        
        // Call AWS
        var response = rekognition.compareFaces(request);
        
        // Translate AWS model → domain model
        return toVerificationResult(response);
    }
    
    private Image toAwsImage(FaceSelfie selfie) {
        return Image.builder()
            .bytes(SdkBytes.fromByteArray(selfie.imageData()))
            .build();
    }
    
    private VerificationResult toVerificationResult(CompareFacesResponse response) {
        if (response.faceMatches().isEmpty()) {
            return new VerificationResult(false, new ConfidenceScore(0.0), List.of());
        }
        
        var match = response.faceMatches().get(0);
        return new VerificationResult(
            true,
            new ConfidenceScore(match.similarity() / 100.0),
            toVerificationChecks(response)
        );
    }
    
    // More translation methods...
}
```

### Benefits of ACL

- [ ] Domain model protected from AWS changes
  - If AWS changes API, only ACL needs updating (domain unchanged)
  - If switch to different provider (Azure Face API), only ACL needs replacing

- [ ] Domain model uses ubiquitous language
  - Domain: `FaceSelfie`, `VerificationResult`, `Confidence Score`
  - AWS: `Image`, `CompareFacesResponse`, `Similarity` (different terms!)

- [ ] Testing easier
  - Domain tests use fake implementation (no AWS calls)
  - ACL integration tests use real AWS (or LocalStack)

### Tasks: Implement ACL Pattern

- [ ] Identify all external systems (list):
  - [ ] AWS Rekognition (biometric verification)
  - [ ] AWS S3 (document storage)
  - [ ] SMS provider (notifications)
  - [ ] Email provider (notifications)
  - [ ] [Add more Day 1...]

- [ ] For each external system:
  - [ ] Define domain interface (port) in `${context}-domain/service/`
  - [ ] Define domain model (separate from external model)
  - [ ] Implement ACL adapter in `${context}-infrastructure/adapter/`
  - [ ] Translate external model → domain model
  - [ ] Translate domain model → external model
  - [ ] Create fake implementation for testing

- [ ] Document ACL strategy (ADR):
  - [ ] When to create ACL (always for external systems)
  - [ ] Where to put ACL code (infrastructure layer)
  - [ ] How to test ACL (integration tests with Testcontainers/LocalStack)

---

## Context Integration Testing

**Goal:** Verify bounded contexts integrate correctly via domain events.

### Test Scenario: Customer Onboarding → Compliance Context

```java
@SpringBootTest
@Testcontainers
class OnboardingComplianceIntegrationTest {
    
    @Container
    static LocalStackContainer localstack = new LocalStackContainer(DockerImageName.parse("localstack/localstack"))
        .withServices(LocalStackContainer.Service.SNS, LocalStackContainer.Service.SQS);
    
    @Autowired
    private OnboardingApplicationService onboardingService;
    
    @Autowired
    private ComplianceCheckService complianceService;
    
    @Test
    void whenApplicationSubmitted_thenComplianceCheckTriggered() {
        // Given: Onboarding context publishes ApplicationSubmittedEvent
        var command = new SubmitApplicationCommand(applicantId, documents);
        
        // When: Submit application
        onboardingService.submitApplication(command);
        
        // Then: Compliance context receives event and creates compliance check
        await().atMost(5, SECONDS).untilAsserted(() -> {
            var complianceCheck = complianceService.findByApplicantId(applicantId);
            assertThat(complianceCheck).isPresent();
            assertThat(complianceCheck.get().getStatus()).isEqualTo(ComplianceStatus.PENDING);
        });
    }
}
```

### Tasks: Integration Testing

- [ ] Create integration tests for each context boundary
- [ ] Test pattern: Context A publishes event → Context B consumes → Verify B's state
- [ ] Use Testcontainers for infrastructure:
  - [ ] LocalStack (SNS/SQS)
  - [ ] PostgreSQL (database)
- [ ] Test event publishing:
  - [ ] Event published to SNS
  - [ ] Event received from SQS
  - [ ] Event processed correctly
- [ ] Test event failure scenarios:
  - [ ] Event processing fails → retries
  - [ ] Event processing fails repeatedly → dead letter queue
- [ ] Run integration tests in CI/CD pipeline

---

## Verification - Phase 0.5

- [ ] Bounded contexts identified and documented (validated with domain experts)
- [ ] Context map created (shows relationships, approved by team)
- [ ] Module structure created (one context = 4 modules: domain, application, infrastructure, boot)
- [ ] ArchUnit rules enforce context isolation (tests pass)
- [ ] Ubiquitous language documented per context (workshop completed)
- [ ] ACL pattern documented and implemented for external systems
- [ ] Integration tests verify context-to-context communication
- [ ] Team understands bounded context strategy (knowledge sharing session completed)

---

## Summary

**Phase 0.5 establishes strategic DDD foundation:**
- **Bounded Contexts:** What are the major parts of the system?
- **Context Map:** How do they relate?
- **Ubiquitous Language:** What vocabulary do we use?
- **Module Structure:** How do we organize code?
- **Integration:** How do contexts communicate?
- **ACL:** How do we protect domain from external changes?

**This phase CANNOT be fully completed pre-Day 1** because bounded contexts emerge from requirements. But you CAN scaffold the structure (modules, ACL pattern, integration tests) so it's easy to add contexts when requirements are clear.

**Day 1 Priority:** Meet with domain experts, run ubiquitous language workshop, identify actual bounded contexts, update this Phase 0.5 with real information.

**Estimated Time:** 
- Initial scaffolding (pre-Day 1): 1-2 days
- Workshop + refinement (post-Day 1): 2-3 days
- **Total: 3-5 days**

**Estimated Tasks: 85 tasks** (counted from checkboxes above)

Good luck! 🚀

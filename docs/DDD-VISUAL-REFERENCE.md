# DDD Architecture Visual Reference

Quick visual references for bounded contexts, module structure, and patterns.

---

## Bounded Context Map (Example)

```mermaid
graph TB
    subgraph "External Systems"
        AWS[AWS Rekognition<br/>Face Verification]
        S3[AWS S3<br/>Document Storage]
        SMS[SMS Provider<br/>Notifications]
    end
    
    subgraph "Identity & Access Context"
        IAM[User Management<br/>Authentication<br/>Authorization]
    end
    
    subgraph "Customer Onboarding Context"
        ONBOARD[Onboarding Application<br/>Customer Registration<br/>KYC Process]
    end
    
    subgraph "Document Management Context"
        DOC[Document Storage<br/>Lifecycle Management<br/>Retention Policies]
    end
    
    subgraph "Compliance & Audit Context"
        COMP[FICA Checks<br/>POPIA Compliance<br/>Risk Assessment<br/>Audit Logging]
    end
    
    subgraph "Notification Context"
        NOTIF[SMS/Email/Push<br/>Communication Templates]
    end
    
    IAM -->|JWT Token<br/>REST API| ONBOARD
    ONBOARD -->|OnboardingSubmitted<br/>Domain Event| COMP
    ONBOARD -->|DocumentUploadRequested<br/>Domain Event| DOC
    ONBOARD -->|NotificationRequested<br/>Domain Event| NOTIF
    COMP -->|ComplianceCheckCompleted<br/>Domain Event| ONBOARD
    DOC -->|DocumentUploaded<br/>Domain Event| ONBOARD
    ONBOARD -->|ACL<br/>REST API| AWS
    DOC -->|ACL<br/>SDK| S3
    NOTIF -->|ACL<br/>REST API| SMS
    
    classDef context fill:#e1f5ff,stroke:#0066cc,stroke-width:2px
    classDef external fill:#ffe1e1,stroke:#cc0000,stroke-width:2px
    class IAM,ONBOARD,DOC,COMP,NOTIF context
    class AWS,S3,SMS external
```

**Legend:**
- **Blue boxes:** Bounded contexts (your domain)
- **Red boxes:** External systems (third-party)
- **Solid arrows:** Integration type (REST API, Domain Events, ACL)

**Context Relationships:**
- **Customer/Supplier:** One context provides service to another (e.g., IAM → Onboarding)
- **Partnership:** Close collaboration (e.g., Onboarding ↔ Compliance)
- **ACL:** Anti-Corruption Layer protects domain from external changes

---

## Module Structure Per Context

```
project-root/
│
├── pom.xml (or build.gradle)          ← Parent POM, dependency management
│
├── onboarding-context/                ← ONE BOUNDED CONTEXT
│   │
│   ├── onboarding-domain/             ← PURE DOMAIN LOGIC (no Spring!)
│   │   ├── src/main/java/
│   │   │   └── com/acmebank/onboarding/domain/
│   │   │       ├── model/             ← Aggregates, Entities, Value Objects
│   │   │       │   ├── OnboardingApplication.java (aggregate root)
│   │   │       │   ├── Applicant.java (entity)
│   │   │       │   ├── OnboardingStatus.java (value object)
│   │   │       │   └── Age.java (value object)
│   │   │       │
│   │   │       ├── event/             ← Domain Events
│   │   │       │   ├── OnboardingSubmittedEvent.java
│   │   │       │   └── OnboardingApprovedEvent.java
│   │   │       │
│   │   │       ├── repository/        ← Repository Interfaces (PORTS)
│   │   │       │   └── OnboardingRepository.java (interface)
│   │   │       │
│   │   │       ├── service/           ← Domain Services
│   │   │       │   └── RiskAssessmentService.java (interface)
│   │   │       │
│   │   │       └── exception/         ← Domain Exceptions
│   │   │           └── OnboardingException.java
│   │   │
│   │   └── pom.xml                    ← NO Spring dependencies!
│   │
│   ├── onboarding-application/        ← USE CASES (Commands, Queries, DTOs)
│   │   ├── src/main/java/
│   │   │   └── com/acmebank/onboarding/application/
│   │   │       ├── command/           ← Commands (write operations)
│   │   │       │   ├── SubmitOnboardingCommand.java
│   │   │       │   └── SubmitOnboardingCommandHandler.java
│   │   │       │
│   │   │       ├── query/             ← Queries (read operations)
│   │   │       │   ├── GetOnboardingQuery.java
│   │   │       │   └── GetOnboardingQueryHandler.java
│   │   │       │
│   │   │       ├── dto/               ← Data Transfer Objects
│   │   │       │   ├── OnboardingDTO.java
│   │   │       │   └── CreateOnboardingRequest.java
│   │   │       │
│   │   │       └── mapper/            ← Domain ↔ DTO Mapping
│   │   │           └── OnboardingMapper.java (MapStruct)
│   │   │
│   │   └── pom.xml                    ← Depends on: onboarding-domain
│   │
│   ├── onboarding-infrastructure/     ← FRAMEWORK, DATABASE, EXTERNAL APIs
│   │   ├── src/main/java/
│   │   │   └── com/acmebank/onboarding/infrastructure/
│   │   │       ├── persistence/       ← JPA Repositories (ADAPTERS)
│   │   │       │   ├── JpaOnboardingRepository.java (impl)
│   │   │       │   └── OnboardingEntity.java (JPA entity)
│   │   │       │
│   │   │       ├── messaging/         ← Event Publishers/Subscribers
│   │   │       │   ├── SnsEventPublisher.java
│   │   │       │   └── SqsEventSubscriber.java
│   │   │       │
│   │   │       ├── rest/              ← REST Controllers
│   │   │       │   └── OnboardingController.java
│   │   │       │
│   │   │       ├── config/            ← Spring Configuration
│   │   │       │   ├── DatabaseConfig.java
│   │   │       │   └── SecurityConfig.java
│   │   │       │
│   │   │       └── adapter/           ← Anti-Corruption Layers (ACL)
│   │   │           └── AwsRekognitionAdapter.java
│   │   │
│   │   └── pom.xml                    ← Depends on: domain, application, Spring Boot
│   │
│   └── onboarding-boot/               ← SPRING BOOT APPLICATION
│       ├── src/main/java/
│       │   └── OnboardingApplication.java  ← @SpringBootApplication
│       ├── src/main/resources/
│       │   ├── application.yml        ← Configuration
│       │   └── db/migration/          ← Flyway Migrations
│       │       └── V1__create_onboarding_tables.sql
│       └── pom.xml                    ← Depends on: infrastructure
│
├── document-context/                  ← ANOTHER BOUNDED CONTEXT
│   ├── document-domain/
│   ├── document-application/
│   ├── document-infrastructure/
│   └── document-boot/
│
├── compliance-context/                ← ANOTHER BOUNDED CONTEXT
│   ├── compliance-domain/
│   ├── compliance-application/
│   ├── compliance-infrastructure/
│   └── compliance-boot/
│
└── shared-kernel/                     ← SHARED CODE (minimal!)
    └── src/main/java/
        └── com/acmebank/shared/
            ├── Money.java             ← Shared value objects only
            ├── Address.java
            └── Result.java            ← Result pattern
```

**Key Principles:**
1. **One bounded context = 4 modules** (domain, application, infrastructure, boot)
2. **Domain module is pure Java** (no Spring, no JPA annotations)
3. **Infrastructure depends on domain** (never vice versa)
4. **Shared kernel is minimal** (prefer duplication over sharing)

---

## Hexagonal Architecture Layers

```mermaid
graph LR
    subgraph "External World"
        REST[REST API<br/>HTTP Requests]
        DB[(Database<br/>PostgreSQL)]
        AWS[AWS Services<br/>Rekognition, S3]
        QUEUE[Message Queue<br/>SNS/SQS]
    end
    
    subgraph "Infrastructure Layer (Adapters)"
        CTRL[Controllers<br/>REST Endpoints]
        REPO[JPA Repositories<br/>Database Access]
        MSG[Event Publishers<br/>SQS/SNS Clients]
        ACL[Anti-Corruption<br/>Layers]
    end
    
    subgraph "Application Layer"
        CMD[Command Handlers<br/>Use Cases]
        QUERY[Query Handlers<br/>Read Operations]
        DTO[DTOs<br/>Data Mapping]
    end
    
    subgraph "Domain Layer (Core)"
        AGG[Aggregates<br/>Business Rules]
        VO[Value Objects<br/>Immutable Data]
        EVENTS[Domain Events<br/>Business Facts]
        PORTS[Repository Ports<br/>Interfaces]
    end
    
    REST -->|HTTP| CTRL
    CTRL -->|Command/Query| CMD
    CTRL -->|Command/Query| QUERY
    CMD -->|Uses| AGG
    QUERY -->|Uses| AGG
    AGG -->|Contains| VO
    AGG -->|Publishes| EVENTS
    AGG -->|Uses| PORTS
    PORTS -->|Implemented by| REPO
    REPO -->|SQL| DB
    CMD -->|Uses| PORTS
    EVENTS -->|Published by| MSG
    MSG -->|SNS/SQS| QUEUE
    ACL -->|Translates| AWS
    CMD -->|Calls| ACL
    
    classDef domain fill:#e8f4f8,stroke:#0066cc,stroke-width:3px
    classDef application fill:#fff4e1,stroke:#ff9900,stroke-width:2px
    classDef infrastructure fill:#f0f0f0,stroke:#666666,stroke-width:2px
    classDef external fill:#ffe1e1,stroke:#cc0000,stroke-width:2px
    
    class AGG,VO,EVENTS,PORTS domain
    class CMD,QUERY,DTO application
    class CTRL,REPO,MSG,ACL infrastructure
    class REST,DB,AWS,QUEUE external
```

**Flow:**
1. **REST API** (external) → **Controller** (infrastructure)
2. **Controller** → **Command Handler** (application)
3. **Command Handler** → **Aggregate** (domain) - business logic executed
4. **Aggregate** → **Repository Port** (domain interface)
5. **Repository Port** → **JPA Repository** (infrastructure implementation)
6. **JPA Repository** → **Database** (external)

**Key:**
- **Blue (Domain):** Pure business logic, no framework dependencies
- **Orange (Application):** Use cases, orchestration, DTO mapping
- **Gray (Infrastructure):** Framework code, external integrations
- **Red (External):** Outside system (REST clients, databases, AWS)

---

## Aggregate Design Pattern

```mermaid
graph TB
    subgraph "Aggregate Boundary (Consistency)"
        ROOT[Aggregate Root<br/>OnboardingApplication<br/>🔑 ID: OnboardingId]
        
        subgraph "Entities (Within Aggregate)"
            ENT1[Child Entity<br/>Document<br/>ID: DocumentId]
            ENT2[Child Entity<br/>VerificationResult<br/>ID: VerificationId]
        end
        
        subgraph "Value Objects (Within Aggregate)"
            VO1[Age<br/>immutable]
            VO2[OnboardingStatus<br/>immutable]
            VO3[RiskScore<br/>immutable]
        end
        
        ROOT -->|Contains| ENT1
        ROOT -->|Contains| ENT2
        ROOT -->|Has| VO1
        ROOT -->|Has| VO2
        ROOT -->|Has| VO3
    end
    
    subgraph "Other Aggregates (Referenced by ID)"
        AGG2[Customer Aggregate<br/>ID: CustomerId]
        AGG3[Account Aggregate<br/>ID: AccountId]
    end
    
    ROOT -.->|References by ID only| AGG2
    ROOT -.->|References by ID only| AGG3
    
    classDef root fill:#ff9999,stroke:#cc0000,stroke-width:3px
    classDef entity fill:#ffcc99,stroke:#ff9900,stroke-width:2px
    classDef vo fill:#ccffcc,stroke:#00cc00,stroke-width:2px
    classDef external fill:#ccccff,stroke:#0000cc,stroke-width:2px,stroke-dasharray: 5 5
    
    class ROOT root
    class ENT1,ENT2 entity
    class VO1,VO2,VO3 vo
    class AGG2,AGG3 external
```

**Rules:**
1. **One repository per aggregate root** (not per entity!)
2. **Modify aggregate through root only** (entities can't be accessed directly)
3. **Transaction boundary = aggregate boundary** (save entire aggregate in one transaction)
4. **Reference other aggregates by ID** (no object references)

**Example Code:**
```java
@Aggregate
public class OnboardingApplication {  // Aggregate Root
    @AggregateIdentifier
    private OnboardingId id;
    
    // Entities within aggregate (full objects)
    private List<Document> documents;
    
    // Value objects within aggregate (full objects)
    private OnboardingStatus status;
    private Age applicantAge;
    
    // References to other aggregates (IDs only!)
    private CustomerId customerId;
    private AccountId accountId;  // Don't load Account object!
    
    // Business logic (enforce invariants)
    public Result<Void> submit() {
        if (applicantAge.value() < 18) {
            return Result.failure("Must be 18+");
        }
        if (documents.size() < 2) {
            return Result.failure("Need at least 2 documents");
        }
        this.status = OnboardingStatus.SUBMITTED;
        registerEvent(new OnboardingSubmittedEvent(this.id));
        return Result.success();
    }
}
```

---

## Domain Event Flow

```mermaid
sequenceDiagram
    participant Client as REST Client
    participant API as REST Controller<br/>(Infrastructure)
    participant App as Command Handler<br/>(Application)
    participant Agg as Aggregate<br/>(Domain)
    participant Repo as Repository<br/>(Infrastructure)
    participant DB as Database
    participant Pub as Event Publisher<br/>(Infrastructure)
    participant SNS as AWS SNS
    participant SQS as AWS SQS
    participant Sub as Event Subscriber<br/>(Other Context)
    
    Client->>API: POST /onboarding/submit
    API->>App: SubmitOnboardingCommand
    App->>Repo: findById(onboardingId)
    Repo->>DB: SELECT * FROM onboarding
    DB-->>Repo: OnboardingEntity
    Repo-->>App: OnboardingApplication (domain)
    App->>Agg: onboarding.submit()
    Note over Agg: Business rules<br/>invariants checked
    Agg->>Agg: registerEvent(OnboardingSubmittedEvent)
    Agg-->>App: Result.success()
    App->>Repo: save(onboarding)
    Repo->>DB: UPDATE onboarding SET status='SUBMITTED'
    DB-->>Repo: OK
    Repo-->>App: Saved
    App->>Pub: publish(OnboardingSubmittedEvent)
    Pub->>SNS: PublishMessage(event)
    SNS->>SQS: Route to subscribed queues
    SQS->>Sub: Poll message (async)
    Note over Sub: Compliance context<br/>reacts to event
    Sub->>Sub: checkCompliance()
    API-->>Client: 200 OK {onboardingId}
```

**Key Points:**
1. **Domain event registered** inside aggregate (not published yet)
2. **Aggregate saved** to database (transaction)
3. **Event published** AFTER save (ensures consistency)
4. **Other contexts subscribe** (loose coupling, async)
5. **Client gets response** immediately (doesn't wait for subscribers)

---

## Result Pattern (Railway-Oriented Programming)

```mermaid
graph LR
    START([Start]) --> CHECK1{Age >= 18?}
    CHECK1 -->|Yes| CHECK2{Status == DRAFT?}
    CHECK1 -->|No| FAIL1[Result.failure<br/>'Age too low']
    CHECK2 -->|Yes| CHECK3{Has documents?}
    CHECK2 -->|No| FAIL2[Result.failure<br/>'Invalid status']
    CHECK3 -->|Yes| SUCCESS[Result.success<br/>Update status<br/>Publish event]
    CHECK3 -->|No| FAIL3[Result.failure<br/>'Missing documents']
    
    FAIL1 --> RETURN([Return Result])
    FAIL2 --> RETURN
    FAIL3 --> RETURN
    SUCCESS --> RETURN
    
    classDef success fill:#ccffcc,stroke:#00cc00,stroke-width:2px
    classDef failure fill:#ffcccc,stroke:#cc0000,stroke-width:2px
    classDef check fill:#ffffcc,stroke:#cccc00,stroke-width:2px
    
    class SUCCESS success
    class FAIL1,FAIL2,FAIL3 failure
    class CHECK1,CHECK2,CHECK3 check
```

**Why Result Pattern?**
- ❌ **Don't throw exceptions for business rules** (expected failures)
- ✅ **Return errors as values** (explicit, testable, performant)
- ✅ **Clear API** (caller knows errors are possible)

**Example:**
```java
public Result<Void> submit() {
    var errors = new ArrayList<DomainError>();
    
    if (age < 18) errors.add(new DomainError("AGE_TOO_LOW", "Must be 18+"));
    if (status != DRAFT) errors.add(new DomainError("INVALID_STATUS", "Not draft"));
    if (documents.isEmpty()) errors.add(new DomainError("NO_DOCS", "Need documents"));
    
    if (!errors.isEmpty()) {
        return Result.failure(errors);  // ✅ Return errors, don't throw
    }
    
    this.status = SUBMITTED;
    return Result.success();  // ✅ Happy path
}
```

---

## Saga Pattern (Distributed Transaction)

```mermaid
graph TD
    START([Start Saga]) --> STEP1[Step 1:<br/>Create Customer]
    STEP1 -->|Success| STEP2[Step 2:<br/>Upload Documents]
    STEP1 -->|Failure| ABORT([Abort Saga])
    
    STEP2 -->|Success| STEP3[Step 3:<br/>Verify Identity]
    STEP2 -->|Failure| COMP1[Compensate:<br/>Delete Customer]
    
    STEP3 -->|Success| STEP4[Step 4:<br/>Create Account]
    STEP3 -->|Failure| COMP2[Compensate:<br/>Delete Documents]
    
    STEP4 -->|Success| COMPLETE([Saga Complete])
    STEP4 -->|Failure| COMP3[Compensate:<br/>Delete Verification]
    
    COMP1 --> ABORT
    COMP2 --> COMP1
    COMP3 --> COMP2
    
    classDef forward fill:#ccffcc,stroke:#00cc00,stroke-width:2px
    classDef compensate fill:#ffcccc,stroke:#cc0000,stroke-width:2px
    classDef terminal fill:#ccccff,stroke:#0000cc,stroke-width:3px
    
    class STEP1,STEP2,STEP3,STEP4 forward
    class COMP1,COMP2,COMP3 compensate
    class START,COMPLETE,ABORT terminal
```

**Saga = Compensating Transactions**
- **Forward:** Execute steps sequentially
- **Compensate:** If step fails, undo previous steps (rollback)
- **Eventual Consistency:** Not ACID, but business-acceptable

**Implementation:** AWS Step Functions (orchestrator)

---

## Anti-Corruption Layer (ACL)

```mermaid
graph LR
    subgraph "Your Domain (Protected)"
        DOM[Domain Model<br/>FaceSelfie<br/>VerificationResult<br/>ConfidenceScore]
    end
    
    subgraph "Anti-Corruption Layer"
        IFACE[Domain Interface<br/>BiometricVerificationService]
        ADAPTER[ACL Adapter<br/>Translates models]
    end
    
    subgraph "External System (Dangerous!)"
        EXT[AWS Rekognition<br/>Different model<br/>Different terms]
    end
    
    DOM -->|Uses| IFACE
    IFACE -->|Implemented by| ADAPTER
    ADAPTER -->|Translates & Calls| EXT
    EXT -.->|Returns| ADAPTER
    ADAPTER -.->|Translates| IFACE
    IFACE -.->|Returns| DOM
    
    classDef domain fill:#e8f4f8,stroke:#0066cc,stroke-width:3px
    classDef acl fill:#fff4e1,stroke:#ff9900,stroke-width:2px
    classDef external fill:#ffe1e1,stroke:#cc0000,stroke-width:2px
    
    class DOM domain
    class IFACE,ADAPTER acl
    class EXT external
```

**Why ACL?**
- **External systems have different models** (AWS: similarity, Your domain: confidence)
- **External systems can change** (AWS updates API → only ACL breaks, domain safe)
- **Your domain stays pure** (no AWS classes in domain code)

**Example:**
```java
// Domain (your model)
public interface BiometricVerificationService {
    VerificationResult verify(FaceSelfie selfie, IdPhoto id);
}

// ACL Adapter (translation layer)
public class AwsRekognitionACL implements BiometricVerificationService {
    public VerificationResult verify(FaceSelfie selfie, IdPhoto id) {
        // Translate: Your model → AWS model
        var awsRequest = new CompareFacesRequest()
            .withSourceImage(toAwsImage(selfie))
            .withTargetImage(toAwsImage(id));
        
        // Call external system
        var awsResponse = rekognition.compareFaces(awsRequest);
        
        // Translate: AWS model → Your model
        return new VerificationResult(
            awsResponse.getMatches().size() > 0,
            awsResponse.getSimilarity() / 100.0  // AWS: 0-100, You: 0.0-1.0
        );
    }
}
```

---

## ArchUnit: Enforce Architecture Rules

```java
// Test: Domain has no framework dependencies
@ArchTest
public static final ArchRule domain_is_pure =
    noClasses().that().resideInPackage("..domain..")
               .should().dependOnClassesThat().resideInPackage("org.springframework..")
               .orShould().dependOnClassesThat().resideInPackage("jakarta.persistence..")
               .because("Domain must be pure Java, no frameworks");

// Test: Bounded contexts are isolated
@ArchTest
public static final ArchRule contexts_isolated =
    noClasses().that().resideInPackage("..onboarding..")
               .should().dependOnClassesThat().resideInPackage("..document..")
               .orShould().dependOnClassesThat().resideInPackage("..compliance..")
               .because("Contexts must use domain events, not direct calls");

// Test: Aggregates reference others by ID only
@ArchTest
public static final ArchRule aggregates_reference_by_id =
    fields().that().areDeclaredInClassesThat().areAnnotatedWith(Aggregate.class)
            .and().haveRawType(resideInPackage("..domain.model.."))
            .should().haveRawType(assignableTo(matching(".*Id")))
            .because("Aggregates reference others by ID only");
```

**Benefits:**
- **Automatically enforced** (tests fail if violated)
- **Prevents architecture erosion** (can't accidentally break rules)
- **Documentation** (rules explain architecture decisions)

---

## Quick Reference: When to Use What

| Pattern | When to Use | When NOT to Use |
|---------|-------------|-----------------|
| **Aggregate** | Group of entities/VOs that change together, protect invariants | Simple CRUD, no business rules |  
| **Value Object** | Immutable concept (Age, Money, Address), no identity | Has identity (ID), mutable state |
| **Domain Event** | Something happened (OnboardingSubmitted), integrate contexts | Synchronous call needed (rare) |
| **Repository** | Load/save aggregates | Load entities within aggregate (use aggregate root!) |
| **Domain Service** | Business logic not belonging to entity | Logic can fit in entity/VO |
| **Application Service** | Orchestrate use case, transaction boundary | Business logic (belongs in domain!) |
| **Result Pattern** | Expected business failures (age < 18) | Infrastructure errors (DB down) |
| **Saga** | Distributed transaction across aggregates | Single aggregate transaction |
| **ACL** | Protect domain from external changes | Internal bounded context (use events) |
| **Bounded Context** | Different language, different team, different  rate of change | Artificially splitting small domain |

---

## Remember!

### ✅ DO
- One repository per aggregate root
- Aggregates reference others by ID
- Use domain events for integration
- Result pattern for business errors
- ACL for external systems
- Pure domain layer (no Spring!)

### ❌ DON'T
- Multiple aggregates in one transaction
- Object references between aggregates
- Direct calls between bounded contexts
- Exceptions for business rules
- Mix external models with domain models
- Put business logic in application layer

---

**For more details, see:**
- [/tmp/ddd-review.md](/tmp/ddd-review.md) - Phase-by-phase review
- [/tmp/phase-0.5-bounded-contexts.md](/tmp/phase-0.5-bounded-contexts.md) - Strategic DDD
- [/tmp/ddd-enhancements.md](/tmp/ddd-enhancements.md) - Tactical patterns
- [/tmp/EXECUTIVE-SUMMARY.md](/tmp/EXECUTIVE-SUMMARY.md) - Action plan

Good luck! 🚀

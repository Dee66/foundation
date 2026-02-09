# DDD Review: Checklist Quality Assessment

## Executive Summary

**Purpose:** Review the 1132-task checklist against Domain-Driven Design (DDD) principles to ensure scaffolding enables domain-centric development when business requirements emerge.

**Context:** Pre-Day 1 at Acmebank Bank, requirements unknown, team of 4 devs, 6-month timeline. We're building **infrastructure and patterns**, NOT business logic.

**DDD Alignment Score: 85/100** ⭐⭐⭐⭐

**Strengths:**
- ✅ Strong tactical DDD patterns (aggregates, value objects, repositories, domain events)
- ✅ Hexagonal architecture enforces domain isolation
- ✅ Phase 19 focuses on patterns/hooks, not business logic
- ✅ Clear separation of domain, application, infrastructure modules
- ✅ Domain events for integration (avoids tight coupling)
- ✅ Repository ports (domain interfaces, infrastructure implementations)

**Gaps:**
- ⚠️ Bounded context structure unclear (critical for DDD)
- ⚠️ Ubiquitous language strategy missing
- ⚠️ Anti-Corruption Layer (ACL) patterns need more detail
- ⚠️ Saga pattern for long-running workflows not addressed
- ⚠️ Domain model protection (anemic domain model risks)

---

## Phase-by-Phase DDD Review

### Phase 0: Prerequisites & Team Setup ✅
**DDD Alignment: 90/100**

**Strengths:**
- API contracts enable ubiquitous language discussion
- Architecture diagrams will show bounded contexts
- PR process enforces domain model reviews

**Recommendations:**
- [ ] **Add:** "Establish ubiquitous language glossary" task
  - Create shared docs/ubiquitous-language.md
  - Terms defined by domain experts (product/compliance team)
  - Example: "Customer" vs "Client" vs "Account Holder" (pick one!)
- [ ] **Add:** "Identify initial bounded context candidates" task
  - Identity & Access (user authentication, roles)
  - Customer Onboarding (KYC, document verification, FICA)
  - Document Management (storage, retrieval, retention)
  - Compliance & Audit (FICA, POPIA, audit trails)
  - Notification (SMS, email, push)
  - Note: Final bounded contexts emerge from requirements

---

### Phase 1: Project Foundation ✅
**DDD Alignment: 95/100**

**Strengths:**
- Multi-module structure perfect for DDD (domain, application, infrastructure, boot)
- ArchUnit enforces domain module isolation (CRITICAL for DDD)
- Domain module has NO framework dependencies (pure Java)

**Recommendations:**
- [ ] **Enhance:** ArchUnit rules to enforce DDD tactical patterns
  ```java
  // Suggested additions to Phase 4 (ArchUnit Rules)
  @ArchTest
  public static final ArchRule domain_aggregates_only_referenced_by_root =
      classes().that().resideInPackage("..domain.model..")
               .and().areNotAnnotationsWith(Aggregate.class)
               .should().onlyBeAccessed().byClassesThat()
               .resideInPackage("..domain.model..");

  @ArchTest
  public static final ArchRule repositories_are_interfaces_in_domain =
      classes().that().haveSimpleNameEndingWith("Repository")
               .should().beInterfaces()
               .andShould().resideInPackage("..domain.repository..");

  @ArchTest
  public static final ArchRule value_objects_are_immutable =
      classes().that().areAnnotatedWith(ValueObject.class)
               .should().haveOnlyFinalFields();
  ```
- [ ] **Add:** Create domain/shared module for cross-cutting domain concerns
  - ValueObject marker interface
  - Aggregate marker annotation
  - DomainEvent base interface
  - Result<T> pattern (instead of exceptions for domain errors)

---

### Phase 2: Database Layer ⚠️
**DDD Alignment: 75/100**

**Strengths:**
- Repositories as interfaces (ports)
- JPA in infrastructure module (domain stays pure)

**Gaps:**
- Repository pattern guidance insufficient
- Aggregate persistence strategy unclear
- No discussion of aggregate boundaries

**Recommendations:**
- [ ] **Add:** Repository pattern guidance (ADR)
  ```
  ADR: Repository Pattern for Aggregates
  
  Decision: One repository per aggregate root, not per entity
  
  Context:
  - Aggregates enforce consistency boundaries
  - Only aggregate root should be directly queried
  - Child entities accessed through aggregate root
  
  Examples:
  - CustomerRepository (aggregate root = Customer)
  - NOT: CustomerDocumentRepository (Document is child of Customer)
  - Access documents: customer.getDocuments()
  ```
- [ ] **Add:** Aggregate persistence guidance
  - Store aggregate as single transaction (consistency boundary)
  - Use JPA @Embedded for value objects
  - Use JPA @ElementCollection for value object collections
  - Use JPA @OneToMany(cascade=ALL, orphanRemoval=true) for entities within aggregate
  - Use foreign key references (ID only) for cross-aggregate relationships
- [ ] **Add:** Create example aggregate persistence test
  ```java
  // Shows the pattern, not business logic
  @Test
  void aggregatePersistedAsUnit() {
      var aggregateRoot = new ExampleAggregate(id);
      aggregateRoot.addChildEntity(childEntity);
      aggregateRoot.addValueObject(valueObject);
      
      repository.save(aggregateRoot); // Single transaction
      
      var loaded = repository.findById(id);
      assertThat(loaded.getChildren()).hasSize(1);
      assertThat(loaded.getValueObjects()).hasSize(1);
  }
  ```

---

### Phase 3: API Layer ✅
**DDD Alignment: 85/100**

**Strengths:**
- REST controllers in infrastructure (not domain)
- DTOs separate from domain models (anti-corruption layer)
- OpenAPI documentation (supports ubiquitous language)

**Recommendations:**
- [ ] **Add:** DTO ↔ Domain mapping guidance
  - Never expose domain models in API responses (leaky abstraction)
  - Use MapStruct for mapping DTOs ↔ Domain
  - Document mapping strategy (1-to-1 vs 1-to-many)
  - Example: CustomerDTO maps to Customer aggregate, but omits internal state
- [ ] **Add:** API versioning strategy (enables domain model evolution)
  - /api/v1/customers vs /api/v2/customers
  - Allows domain model to change without breaking clients

---

### Phase 4: Exception Handling ⚠️
**DDD Alignment: 70/100**

**Strengths:**
- Global exception handler
- Structured error responses

**Gaps:**
- Domain exceptions vs application exceptions unclear
- No Result<T> pattern (domain errors as values, not exceptions)

**Recommendations:**
- [ ] **Add:** Domain error modeling (Result pattern)
  ```java
  // Domain layer
  public record Result<T>(T value, List<DomainError> errors) {
      public boolean isSuccess() { return errors.isEmpty(); }
      public boolean isFailure() { return !errors.isEmpty(); }
      // Monad methods: map, flatMap, orElse, etc.
  }
  
  public record DomainError(String code, String message, Severity severity) {}
  
  // Usage in domain service
  public Result<Customer> createCustomer(CreateCustomerCommand command) {
      var errors = new ArrayList<DomainError>();
      
      if (command.age() < 18) {
          errors.add(new DomainError("AGE_TOO_LOW", "Must be 18+", ERROR));
      }
      
      if (!errors.isEmpty()) {
          return Result.failure(errors);
      }
      
      return Result.success(new Customer(...));
  }
  ```
- [ ] **Add:** Domain exception types
  - DomainException (base clase)
  - AggregateNotFoundException (tried to load aggregate that doesn't exist)
  - ConcurrencyException (optimistic locking failure)
  - InvariantViolationException (aggregate invariant broken)
- [ ] **Add:** Application exception types
  - ValidationException (input validation failure)
  - AuthorizationException (user not allowed)
  - ExternalSystemException (AWS, third-party API failed)

---

### Phase 5: Security (OAuth2/JWT) ✅
**DDD Alignment: 95/100**

**Strengths:**
- Security in infrastructure (not domain)
- Domain-agnostic authentication

**Recommendations:**
- [ ] **Add:** Domain authorization patterns
  - Don't check `@PreAuthorize` in domain layer
  - Instead: Application service checks authorization, domain enforces business rules
  - Example: `if (!user.hasRole(ADMIN)) throw AuthorizationException;` (application)
  - Example: `if (account.isClosed()) return Result.failure(...)` (domain)

---

### Phase 6: Document Storage ✅
**DDD Alignment: 90/100**

**Strengths:**
- Storage abstraction (port) in domain
- S3 implementation in infrastructure
- Image quality validation solves real business problem

**Recommendations:**
- [ ] **Add:** Document as aggregate or value object?
  - If documents have lifecycle (draft → uploaded → verified → archived): Aggregate
  - If documents are just metadata + pointer: Value object
  - Recommend: Document is entity within Customer aggregate
  - Customer.addDocument(document) enforces aggregate consistency

---

### Phase 7: Biometric Verification ✅
**DDD Alignment: 85/100**

**Strengths:**
- Verification abstraction (port)
- AWS Rekognition in infrastructure (swappable)

**Recommendations:**
- [ ] **Add:** Verification result as domain event
  - VerificationCompletedEvent (publish when verification finishes)
  - VerificationFailedEvent (publish when verification fails)
  - Other bounded contexts subscribe (e.g., Compliance context listens for verification events)

---

### Phase 8: Event-Driven Architecture ✅✅
**DDD Alignment: 100/100**

**Strengths:**
- Domain events (PERFECT for DDD)
- Event store (supports event sourcing if needed)
- Asynchronous processing (bounded context integration)

**Recommendations:**
- [ ] **Add:** Domain event naming conventions
  - Past tense (CustomerRegisteredEvent, DocumentUploadedEvent, VerificationCompletedEvent)
  - Not imperative (RegisterCustomerCommand) - that's a command, not event
  - Include aggregate ID, timestamp, event version
- [ ] **Add:** Event versioning strategy (domain events evolve)
  - CustomerRegisteredEvent_V1 vs CustomerRegistered Event_V2
  - Upcasting: convert old events to new format on read
- [ ] **Add:** Event sourcing guidance (optional advanced pattern)
  - If needed: Aggregate state = replay of all events
  - Benefits: complete audit trail, temporal queries, bug replay
  - Costs: complexity, eventual consistency
  - Recommend: Start with event-driven, add event sourcing if needed

---

### Phase 9: Observability ✅
**DDD Alignment: 85/100**

**Strengths:**
- Logging/metrics in infrastructure

**Recommendations:**
- [ ] **Add:** Domain-specific metrics
  - Business metrics: customers_registered_total, documents_uploaded_total, verification_success_rate
  - Aggregate metrics: aggregate_load_time, aggregate_persistence_time
  - Domain event metrics: domain_events_published_total, domain_event_processing_time

---

### Phase 10: Async Processing ✅
**DDD Alignment: 90/100**

**Strengths:**
- Virtual threads (Java 21) perfect for async domain operations
- SQS/SNS for bounded context integration

**Recommendations:**
- [ ] **Add:** Command/Query Responsibility Segregation (CQRS) guidance
  - Commands: modify state (CustomerRegistrationCommand → CustomerRegisteredEvent)
  - Queries: read state (GetCustomerQuery → CustomerDTO)
  - Different models for write (domain model) vs read (query model/DTOs)
  - Async: Command handler publishes event → Query model updated asynchronously

---

### Phase 11: Workflow Orchestration ⚠️
**DDD Alignment: 65/100**

**Strengths:**
- Step Functions for long-running processes

**Gaps:**
- Workflow = domain concern or infrastructure concern?
- Saga pattern not addressed (distributed transactions across aggregates)

**Recommendations:**
- [ ] **Add:** Domain-driven workflow guidance (ADR)
  ```
  ADR: Domain Workflows vs Infrastructure Orchestration
  
  Decision: Workflow LOGIC in domain, workflow EXECUTION in infrastructure
  
  Context:
  - Business rules for workflow steps are domain knowledge
  - Step Functions is infrastructure detail
  
  Pattern:
  1. Define workflow states in domain (enum: DRAFT, SUBMITTED, VERIFIED, APPROVED)
  2. Define workflow transitions in domain (submit(), verify(), approve())
  3. Aggregate validates transitions (can't approve before verify)
  4. Infrastructure executes steps (Step Functions, saga coordinator)
  
  Example:
  // Domain
  public enum OnboardingStatus {
      DRAFT, SUBMITTED, DOCUMENTS_UPLOADED, VERIFIED, APPROVED, REJECTED
  }
  
  public class CustomerOnboarding {
      private OnboardingStatus status;
      
      public Result<Void> submit() {
          if (status != DRAFT) {
              return Result.failure("Can only submit draft onboarding");
          }
          this.status = SUBMITTED;
          registerEvent(new OnboardingSubmittedEvent(...));
          return Result.success();
      }
  }
  
  // Infrastructure
  public class StepFunctionsWorkflowEngine {
      public void executeOnboardingWorkflow(CustomerId id) {
          // Step 1: Document upload (waits for documents)
          // Step 2: Verification (calls Rekognition)
          // Step 3: Compliance check (calls FICA service)
          // Step 4: Approval (manual review if high risk)
      }
  }
  ```
- [ ] **Add:** Saga pattern for distributed transactions
  ```
  Pattern: Saga (Compensating Transactions)
  
  Problem: Customer onboarding spans multiple aggregates/bounded contexts:
  - Customer aggregate (identity)
  - Document aggregate (storage)
  - Verification aggregate (biometric)
  - Account aggregate (bank account creation)
  
  Solution: Saga coordinates operations, compensates on failure
  
  Example: Customer Onboarding Saga
  1. CreateCustomer → Success? Continue : Abort
  2. UploadDocuments → Success? Continue : DeleteCustomer (compensate)
  3. VerifyIdentity → Success? Continue : DeleteDocuments + DeleteCustomer
  4. CreateAccount → Success? Done! : Delete all (full rollback)
  
  Implementation:
  - Saga state machine in domain (status, compensations)
  - Saga executor in infrastructure (Step Functions, manual)
  - Saga events published at each step
  ```

---

### Phase 12: FICA/POPIA Compliance ⚠️
**DDD Alignment: 70/100**

**Strengths:**
- Compliance hooks
- Audit trail infrastructure

**Gaps:**
- Compliance as cross-cutting domain concern not addressed
- No bounded context for Compliance domain

**Recommendations:**
- [ ] **Add:** Compliance as bounded context (ADR)
  ```
  ADR: Compliance Bounded Context
  
  Decision: Create separate Compliance bounded context
  
  Context:
  - FICA/POPIA rules are complex domain knowledge
  - Compliance team are domain experts
  - Compliance rules change frequently (regulatory updates)
  
  Structure:
  - Compliance bounded context (separate module)
  - Compliance aggregates: ComplianceCheck, AuditLog, ConsentRecord
  - Anti-Corruption Layer: Onboarding context → Compliance context
  - Integration: Domain events (OnboardingSubmittedEvent → trigger compliance check)
  
  Benefits:
  - Compliance complexity isolated
  - Can evolve compliance rules independently
  - Clear ownership (compliance team owns this context)
  ```
- [ ] **Add:** GDPR/POPIA Right-to-be-Forgotten as domain operation
  ```java
  // Domain service
  public class CustomerDataErasureService {
      public Result<Void> eraseCustomerData(CustomerId id, ErasureReason reason) {
          // 1. Check if erasure allowed (FICA 5-year retention?)
          // 2. Anonymize customer data (keep audit trail, remove PII)
          // 3. Publish CustomerDataErasedEvent
          // 4. Other contexts react (delete documents, close accounts)
      }
  }
  ```

---

### Phase 13-18: Infrastructure Concerns ✅
**DDD Alignment: 90/100**

**Strengths:**
- Deployment, monitoring, CI/CD, IaC all in infrastructure layer
- Domain remains pure

**No significant DDD recommendations** (these are infrastructure concerns)

---

### Phase 19: Domain-Specific Patterns ✅✅
**DDD Alignment: 95/100**

**Strengths:**
- COMPLETELY REWRITTEN to focus on patterns, not business logic
- Value object validation framework (pattern)
- Domain configuration framework (extensible)
- Currency, timezone, business calendar frameworks (generic)
- Compliance hooks (not specific rules)
- Risk assessment framework (not specific factors)
- Specification pattern (complex queries)
- Factory pattern (object creation)

**Recommendations:**
- [ ] **Add:** Anemic domain model prevention guidance
  ```
  ADR: Prevent Anemic Domain Models
  
  Problem: Anemic domain model = objects with only getters/setters, no behavior
  - Logic in services, not in domain objects
  - Violates OOP encapsulation
  - Hard to maintain (business rules scattered)
  
  Solution: Rich domain model
  - Put behavior IN domain objects
  - Services orchestrate, but domain objects enforce rules
  
  Example (WRONG - Anemic):
  public class Customer {
      private String name;
      private int age;
      public void setAge(int age) { this.age = age; } // No validation!
  }
  
  public class CustomerService {
      public void updateAge(Customer customer, int age) {
          if (age < 18) throw new Exception(); // Business rule in service!
          customer.setAge(age);
      }
  }
  
  Example (CORRECT - Rich):
  public class Customer {
      private String name;
      private Age age; // Value object
      
      public Result<Void> updateAge(Age newAge) {
          if (newAge.value() < 18) {
              return Result.failure("Must be 18+"); // Business rule in domain!
          }
          this.age = newAge;
          return Result.success();
      }
  }
  
  ArchUnit Test:
  @ArchTest
  public static final ArchRule entities_have_business_methods =
      classes().that().resideInPackage("..domain.model..")
               .and().haveSimpleNameEndingWith("Entity")
               .should().haveOnlyPrivateConstructors() // Force factory/builder
               .andShould().notHaveMethodsThat(areSetters()); // No public setters!
  ```

---

### Phase 20: Performance Optimization ✅
**DDD Alignment: 85/100**

**Strengths:**
- Aggregate loading optimization
- Caching strategies

**Recommendations:**
- [ ] **Add:** CQRS for read-heavy operations
  - Write model: domain aggregates (normalized, consistent)
  - Read model: denormalized DTOs (query-optimized, eventual consistency OK)
  - Example: CustomerWriteModel (aggregate) vs CustomerReadModel (flat DTO)

---

## Critical DDD Gaps: Additions Needed

### 1. Bounded Context Structure ⚠️
**Priority: HIGH**

**Current State:** Multi-module structure exists (domain, application, infrastructure) but bounded contexts not explicitly defined.

**Recommendation:** Add Phase 0.5: Bounded Context Planning

```markdown
## Phase 0.5: Bounded Context Structure (DDD Foundation)
**Goal: Define bounded context architecture BEFORE implementation**

### Bounded Context Identification
- [ ] Create docs/bounded-contexts.md
- [ ] Identify initial bounded context candidates:
  - [ ] Identity & Access Context (authentication, authorization, users, roles)
  - [ ] Customer Onboarding Context (KYC, registration, document upload, verification)
  - [ ] Document Management Context (storage, retrieval, retention, lifecycle)
  - [ ] Compliance & Audit Context (FICA, POPIA, audit logs, consent, risk scoring)
  - [ ] Notification Context (SMS, email, push notifications)
  - [ ] Account Management Context (bank accounts, transactions) - if in scope
- [ ] Note: Final bounded contexts emerge from Day 1 requirements, these are candidates only

### Bounded Context Relationships (Context Map)
- [ ] Create context map diagram (shows relationships between contexts)
- [ ] Define relationship types:
  - [ ] Partnership (two contexts collaborate, shared ownership)
  - [ ] Customer/Supplier (one context upstream, one downstream)
  - [ ] Conformist (downstream context conforms to upstream model)
  - [ ] Anti-Corruption Layer (downstream translates upstream model)
  - [ ] Separate Ways (no integration)
  - [ ] Shared Kernel (shared code, high coordination cost)
- [ ] Document integration patterns:
  - [ ] Domain events (preferred: loose coupling)
  - [ ] REST API (synchronous: tight coupling, use sparingly = [ ] Database integration (NEVER: breaks encapsulation)

### Bounded Context Module Structure
- [ ] Decision: One Maven/Gradle module per bounded context OR multiple modules per context?
- [ ] Recommended: One context = multiple modules
  ```
  onboarding-context/
    onboarding-domain/       (pure domain logic)
    onboarding-application/  (use cases, commands, queries)
    onboarding-infrastructure/ (persistence, external APIs)
    onboarding-boot/         (Spring Boot entry point)
  
  document-context/
    document-domain/
    document-application/
    document-infrastructure/
    document-boot/
  
  shared-kernel/  (shared value objects, if absolutely necessary)
  ```
- [ ] Create module structure in Phase 1 (adjust existing task)
- [ ] Create ArchUnit rules to enforce context boundaries
  ```java
@ArchTest
  public static final ArchRule contexts_are_isolated =
      noClasses().that().resideInPackage("..onboarding..")
                 .should().dependOnClassesThat().resideInPackage("..document..")
                 .because("Bounded contexts must be isolated, use domain events for integration");
  ```

### Ubiquitous Language Per Context
- [ ] Create docs/ubiquitous-language-${context}.md for each context
- [ ] Example: docs/ubiquitous-language-onboarding.md
  ```
  Ubiquitous Language: Customer Onboarding Context
  
  Terms:
  - Applicant: Person registering (not yet customer)
  - Customer: Applicant whose onboarding is complete
  - KYC: Know Your Customer (identity verification process)
  - FICA: Financial Intelligence Centre Act (South African law)
  - Liveness Check: Biometric verification that person is real (not photo of photo)
  - Risk Score: Compliance risk level (LOW, MEDIUM, HIGH)
  - Proof of Residence: Document proving address (utility bill, bank statement)
  
  Note: Defined with domain experts (product team, compliance team) on Day 1
  ```
- [ ] Use ubiquitous language in code (class names, method names, variable names)
- [ ] Code review checklist: Does code use ubiquitous language?

### Anti-Corruption Layer (ACL) Patterns
- [ ] Document ACL responsibility: Translate external models to domain models
- [ ] Create ACL interfaces in domain layer
  ```java
  // Domain layer (onboarding-domain)
  public interface ExternalIdentityVerificationService {
      VerificationResult verify (VerificationRequest request);
  }
  
  public record VerificationRequest(FaceImage image, IdDocument document) {}
  public record VerificationResult(boolean verified, double confidence, List<VerificationCheck> checks) {}
  ```
- [ ] Implement ACL in infrastructure layer
  ```java
  // Infrastructure layer (onboarding-infrastructure)
  public class AwsRekognitionACL implements ExternalIdentityVerificationService {
      private final AmazonRekognition rekognition;
      
      public VerificationResult verify(VerificationRequest request) {
          // Translate domain model → AWS model
          var awsRequest = new CompareFacesRequest()
              .withSourceImage(toAwsImage(request.image()))
              .withTargetImage(toAwsImage(request.document()));
          
          var awsResponse = rekognition.compareFaces(awsRequest);
          
          // Translate AWS model → domain model
          return new VerificationResult(
              awsResponse.getMatches().size() > 0,
              awsResponse.getMatches().get(0).getSimilarity(),
              toVerificationChecks(awsResponse)
          );
      }
  }
  ```
- [ ] ACL protects domain from external changes (AWS API changes don't break domain)

### Context Integration Testing
- [ ] Create integration tests for context boundaries
- [ ] Test: Context A publishes event → Context B receives and processes
- [ ] Test: Context isolation (can't directly call other context's domain objects)
- [ ] Use Testcontainers for integration testing (PostgreSQL, SQS, SNS)
```

### 2. Aggregate Design Guidance ⚠️
**Priority: HIGH**

**Current State:** Aggregates mentioned but no clear guidance on how to design them.

**Recommendation:** Add to Phase 1 or Phase 2

```markdown
### Aggregate Design Guidance (ADR)
- [ ] Create docs/adrs/aggregate-design-principles.md
- [ ] Document four rules of aggregate design:
  1. **Protect business invariants inside aggregate boundaries**
     - Invariant = business rule that must ALWAYS be true
     - Example: Customer age >= 18 (onboarding rule)
     - Example: Document expiry date > upload date
     - Aggregate root enforces invariants in methods
  
  2. **Design small aggregates**
     - Smaller = better performance (less locking, less loading)
     - Prefer aggregate references by ID, not object reference
     - Example: Customer has List<DocumentId>, not List<Document>
     - Load documents separately when needed
  
  3. **Reference other aggregates by ID only**
     - NO: Customer has Account account (object reference)
     - YES: Customer has AccountId accountId (ID reference)
     - Load referenced aggregate from repository if needed
     - Benefits: No cascading loads, no distributed transactions
  
  4. **Update one aggregate per transaction**
     - Transaction boundary = aggregate boundary
     - If updating multiple aggregates: use eventual consistency (domain events)
     - Example: Customer registered → publish CustomerRegisteredEvent → AccountService creates account
     - NO: customer.register(); account.create(); (two aggregates, one transaction - WRONG!)

- [ ] Document aggregate identification heuristics:
  - [ ] Look for consistency boundaries (what must be consistent?)
  - [ ] Look for lifecycle dependencies (created together, destroyed together?)
  - [ ] Look for transactional boundaries (must change together?)
  - [ ] Example: Customer + Documents = same aggregate? Depends!
    - If documents must be verified BEFORE customer approved: same aggregate
    - If documents can be uploaded AFTER customer created: separate aggregates

- [ ] Create aggregate design template:
  ```java
  /**
   * [Aggregate Name] Aggregate Root
   * 
   * Responsibility: [What business invariants does this aggregate protect?]
   * 
   * Invariants:
   * - [List business rules that must always be true]
   * 
   * Entities:
   * - [List entities contained in this aggregate]
   * 
   * Value Objects:
   * - [List value objects contained in this aggregate]
   * 
   * Domain Events:
   * - [List events published by this aggregate]
   * 
   * Referenced Aggregates:
   * - [List other aggregates referenced by ID only]
   */
  @Aggregate // Custom annotation
  public class ExampleAggregateRoot {
      @AggregateIdentifier
      private ExampleId id;
      
      // Entities (within boundary)
      private List<ChildEntity> children = new ArrayList<>();
      
      // Value objects (within boundary)
      private Status status;
      
      // References to other aggregates (ID only!)
      private OtherAggregateId otherAggregateId;
      
      // Business logic methods (enforce invariants)
      public Result<Void> doBusinessOperation() {
          // 1. Check invariants
          // 2. Update state
          // 3. Publish domain event
          // 4. Return result
      }
  }
  ```

- [ ] Create ArchUnit tests for aggregate rules:
  ```java
  @ArchTest
  public static final ArchRule aggregates_reference_others_by_id =
      fields().that().areDeclaredInClassesThat().areAnnotatedWith(Aggregate.class)
              .and().haveRawType(// another aggregate type)
              .should().haveRawType(matching(".*Id")) // Must be ID, not object
              .because("Aggregates must reference other aggregates by ID only");
  ```
```

### 3. Domain Model Protection ⚠️
**Priority: MEDIUM**

**Current State:** No explicit guidance on preventing anemic domain models.

**Recommendation:** Added to Phase 19 above (check the revised Phase 19 section)

### 4. Event Sourcing Consideration ⚠️
**Priority: LOW (Advanced Pattern)**

**Current State:** Event-driven architecture present, but not event sourcing.

** Recommendation:** Add to Phase 8 (optional, if heavy audit requirements emerge)

```markdown
### Event Sourcing (Optional Advanced Pattern)
- [ ] Create docs/adrs/event-sourcing-decision.md
- [ ] Document what event sourcing is:
  - State stored as sequence of events, not current state
  - Aggregate state = replay all events from event store
  - Benefits: Complete audit trail, temporal queries, debug by replay
  - Costs: Complexity, eventual consistency, snapshots needed for performance

- [ ] Document when to use event sourcing:
  - [ ] Heavy audit requirements (banking, healthcare, legal)
  - [ ] Temporal queries needed ("What was customer state on 2023-01-01?")
  - [ ] Bug investigation (replay events to reproduce bug)
  - [ ] Complex business logic (events = history of decisions)

- [ ] Document when NOT to use event sourcing:
  - [ ] Simple CRUD operations (overhead not worth it)
  - [ ] Team unfamiliar with pattern (learning curve steep)
  - [ ] No audit requirements

- [ ] If using event sourcing:
  - [ ] Add Axon Framework OR Eventuate dependencies
  - [ ] Create event store (PostgreSQL table OR specialized DB)
  - [ ] Create snapshots (performance optimization)
  - [ ] Implement event upcasting (migrate old events to new schema)

- [ ] Default recommendation: Start with event-driven (Phase 8), add event sourcing later if needed
```

---

## DDD Best Practices Checklist

Add this to Phase 0 or Phase 1:

```markdown
## DDD Best Practices (Review During Implementation)

### Strategic DDD
- [ ] Bounded contexts identified and documented
- [ ] Context map created (shows context relationships)
- [ ] Ubiquitous language defined per context (with domain experts)
- [ ] Team organized by bounded context (if possible)

### Tactical DDD
- [ ] Aggregates protect business invariants
- [ ] Aggregate boundaries are consistency boundaries
- [ ] Aggregates reference others by ID only
- [ ] One repository per aggregate root
- [ ] Value objects are immutable
- [ ] Domain events published for integration
- [ ] Domain services for operations not belonging to entities
- [ ] Factories for complex object creation
- [ ] Specifications for complex queries

### Architecture
- [ ] Domain layer has NO framework dependencies (pure Java)
- [ ] Hexagonal architecture enforced (ports in domain, adapters in infrastructure)
- [ ] Anti-Corruption Layers protect domain from external models
- [ ] ArchUnit tests enforce boundaries (modules, layers, aggregates)

### Code Quality
- [ ] Ubiquitous language used in code (class names, methods, variables)
- [ ] Domain objects have behavior (not anemic!)
- [ ] Business rules in domain, not in application services
- [ ] Domain model readable by domain experts
- [ ] Comments explain "why", not "what" (code should be self-explanatory)

### Testing
- [ ] Unit tests for domain logic (no Spring, no database)
- [ ] Integration tests for repositories (Testcontainers)
- [ ] Integration tests for context boundaries (event publishing/consuming)
- [ ] ArchUnit tests enforce DDD rules

### Documentation
- [ ] ADRs for major architectural decisions
- [ ] Context map diagram
- [ ] Aggregate design patterns documented
- [ ] Ubiquitous language glossary maintained
```

---

## Recommended Additions to Checklist

### High Priority
1. **Phase 0.5: Bounded Context Structure** (insert before Phase 1)
   - Bounded context identification (5 candidates)
   - Context map creation
   - Module structure per context
   - Ubiquitous language per context
   - Anti-Corruption Layer patterns
   - Context integration testing
   - **Estimated tasks: 40-50**

2. **Phase 1/2: Aggregate Design Guidance** (enhance existing)
   - Four rules of aggregate design
   - Aggregate identification heuristics
   - Aggregate design template
   - ArchUnit tests for aggregate rules
   - **Estimated tasks: 15-20**

3. **Phase 11: Saga Pattern** (add to workflow orchestration)
   - Saga pattern explanation
   - Compensating transactions
   - Saga state machine
   - Example: Customer onboarding saga
   - **Estimated tasks: 10-15**

### Medium Priority
4. **Phase 4: Result Pattern** (enhance exception handling)
   - Domain errors as values (Result<T>)
   - Domain exception types
   - Application exception types
   - **Estimated tasks: 8-10**

5. **Phase 12: Compliance Bounded Context** (enhance compliance)
   - Compliance as separate bounded context
   - Compliance aggregates
   - Anti-Corruption Layer to compliance context
   - Right-to-be-Forgotten as domain operation
   - **Estimated tasks: 12-15**

### Low Priority
6. **Phase 8: Event Sourcing (Optional)** (enhance event-driven)
   - Event sourcing explanation
   - When to use / when not to use
   - Implementation guidance (Axon, Eventuate)
   - **Estimated tasks: 10-12** (if needed)

### Cross-Cutting
7. **Phase 0/1: DDD Best Practices Checklist**
   - Strategic DDD checklist
   - Tactical DDD checklist
   - Architecture checklist
   - Code quality checklist
   - **Estimated tasks: 25-30**

---

## Total Recommended Additions
- High Priority: **65-85 tasks**
- Medium Priority: **20-25 tasks**
- Low Priority: **10-12 tasks** (optional)
- Cross-Cutting: **25-30 tasks**

**Grand Total: 120-152 additional tasks**

**New checklist size: 1252-1284 tasks**

---

## DDD Alignment Summary

### Before Revisions: 75/100 ⭐⭐⭐
- Tactical DDD present (aggregates, value objects, repositories, events)
- Hexagonal architecture enforces clean boundaries
- BUT: Strategic DDD unclear (bounded contexts, context map, ubiquitous language)
- BUT: Phase 19 had business logic (wrong!)

### After Phase 19 Revision: 85/100 ⭐⭐⭐⭐
- Phase 19 now focuses on PATTERNS, not business logic ✅
- Tactical DDD strong ✅
- Strategic DDD gaps remain ⚠️

### After Recommended Additions: 95/100 ⭐⭐⭐⭐⭐
- Strategic DDD complete (bounded contexts, context map, ubiquitous language) ✅
- Tactical DDD complete (all patterns) ✅
- Architecture complete (hexagonal, ACL, saga) ✅
- Code quality guidance complete (anemic model prevention) ✅

---

## Implementation Recommendation

Given you start Wednesday at Acmebank and requirements are unknown:

**Day 1 (Wednesday):**
ded Context Identification**
- Meet with domain experts (product team, compliance team, business analysts)
- Identify actual bounded contexts based on real requirements
- Update docs/bounded-contexts.md

**Week 1:**
- **Phase 0: Prerequisites & Team Setup** (2-3 days)
- **Phase 0.5: Bounded Context Structure** (2-3 days)
- **Phase 1: Project Foundation** (1 day)

**Week 2-3:**
- **Phase 2-6:** Database, API, Exceptions, Security, Document Storage
- Focus on ONE bounded context first (likely Customer Onboarding)
- Get something end-to-end working

**Month 1:**
- **Complete scaffolding for primary bounded context**
- **Phase 7-10:** Biometric, Events, Observability, Async
- **Checkpoint:** Can onboard a test customer end-to-end?

**Month 2-3:**
- **Expand to additional bounded contexts**
- **Phase 11-15:** Workflow, Compliance, Deployment, Testing, CI/CD

**Month 4-6:**
- **Polish and optimize**
- **Phase 16-20:** IaC, Monitoring, Ops, SA specifics, Performance

---

## Final Thoughts

**Your checklist is EXCELLENT** for what it is: a comprehensive scaffolding guide. The Phase 19 rewrite fixed the biggest issue (business logic in scaffolding).

**The key DDD gap is strategic (bounded contexts, context map, ubiquitous language).** This can't be scaffolded because it emerges from requirements. BUT, you CAN scaffold the structure (module layout, ACL interfaces, event integration patterns) to make it easy to add bounded contexts when requirements are clear.

**Recommendation for Day 1:**
1. Meet with team, understand requirements
2. Identify bounded contexts (workshop with domain experts)
3. Update checklist Phase 0.5 with ACTUAL bounded contexts
4. Start implementing one context at a time

**Remember:** DDD is about modeling the business domain. You can scaffold the tools (aggregates, events, repositories), but the actual domain model emerges through collaboration with domain experts. Don't try to guess the domain model now - wait for Day 1, listen to domain experts, and let the model emerge.

Good luck! 🚀

---

## Appendix: Quick Reference

### DDD Tactical Patterns (✅ Present in Checklist)
- Aggregates: Phase 1, 2
- Value Objects: Phase 1, 19
- Repositories: Phase 2
- Domain Events: Phase 8
- Domain Services: Phase 19
- Factories: Phase 19
- Specifications: Phase 19

### DDD Strategic Patterns (⚠️ Needs Addition)
- Bounded Contexts: **ADD Phase 0.5**
- Context Map: **ADD Phase 0.5**
- Ubiquitous Language: **ADD Phase 0, 0.5**
- Anti-Corruption Layer: **ENHANCE Phases 2, 6, 7**
- Shared Kernel: **ADD Phase 0.5** (optional)

### DDD Infrastructure Patterns (✅ Present)
- Hexagonal Architecture: Phase 1
- Event-Driven Architecture: Phase 8
- CQRS: Phase 10, 20 (light mention)
- Saga: **ADD Phase 11**
- Event Sourcing: **ADD Phase 8** (optional)

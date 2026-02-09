# High-Priority DDD Enhancements for Existing Phases

**Purpose:** Critical DDD patterns to add to existing checklist phases.

**Estimate:** 65-85 additional tasks across Phases 1, 2, 4, 11, 12.

---

## Enhancement 1: Aggregate Design Guidance (Add to Phase 2)

**Location:** Insert after "Repository Pattern" section in Phase 2

### Four Rules of Aggregate Design

- [ ] Create `docs/adrs/aggregate-design-principles.md`

```markdown
# ADR: Aggregate Design Principles

## Context
Aggregates are the cornerstone of tactical DDD. Poor aggregate design leads to:
- Performance problems (loading too much data)
- Concurrency conflicts (locking too many records)
- Consistency issues (invariants not enforced)
- Tight coupling (aggregates depend on each other)

## Decision
Follow these four rules for all aggregate design:

### Rule 1: Protect Business Invariants Inside Aggregate Boundaries

**Invariant:** A business rule that must ALWAYS be true.

**Examples:**
- Customer must be 18+ to open account
- Document expiry date must be > upload date
- Aggregate total must match sum of line items
- Account balance cannot be negative (unless overdraft approved)

**Pattern:**
```java
public class CustomerOnboarding {
    private Age applicantAge;
    private OnboardingStatus status;
    
    public Result<Void> submit() {
        // Enforce invariant: Must be 18+ to submit
        if (applicantAge.value() < 18) {
            return Result.failure("Applicant must be 18 or older");
        }
        
        // Enforce invariant: Can only submit draft applications
        if (status != OnboardingStatus.DRAFT) {
            return Result.failure("Can only submit draft applications");
        }
        
        // Update state
        this.status = OnboardingStatus.SUBMITTED;
        registerEvent(new OnboardingSubmittedEvent(this.id));
        
        return Result.success();
    }
}
```

**Key Point:** If multiple objects must change together to maintain consistency → they belong in the same aggregate.

---

### Rule 2: Design Small Aggregates

**Problem:** Large aggregates = performance problems
- Slow to load (many entities, many joins)
- Slow to save (many rows to update)
- High concurrency conflicts (many users trying to modify same aggregate)

**Solution:** Prefer small aggregates, reference others by ID only.

**Example (WRONG - Too Large):**
```java
public class Customer {
    private CustomerId id;
    private List<Document> documents;        // ❌ Full objects
    private List<Transaction> transactions;  // ❌ Full objects  
    private Account account;                 // ❌ Full object
    
    // Loading one customer = loading 100s of documents + 1000s of transactions + account!
}
```

**Example (CORRECT - Small):**
```java
public class Customer {
    private CustomerId id;
    private List<DocumentId> documentIds;    // ✅ IDs only
    // No transactions (separate aggregate)
    private AccountId accountId;             // ✅ ID only
    
    // Load customer = fast (only customer data)
    // Load documents when needed: documentRepository.findById(documentId)
}
```

**Heuristic:** If you don't need the data 80% of the time, it should be a separate aggregate.

---

### Rule 3: Reference Other Aggregates By ID Only

**Pattern:** Use foreign keys (IDs), not object references.

**Benefits:**
- No cascading loads (load only what you need)
- No distributed transactions (one aggregate per transaction)
- Clear boundaries (aggregate = consistency boundary)

**Example:**
```java
public class OnboardingApplication {
    private OnboardingId id;
    private ApplicantId applicantId;        // ✅ ID reference
    private List<DocumentId> documentIds;   // ✅ ID references
    
    // NOT:
    // private Applicant applicant;         // ❌ Object reference
    // private List<Document> documents;    // ❌ Object references
}

// To load referenced aggregate:
public class OnboardingApplicationService {
    public void processApplication(OnboardingId id) {
        var application = onboardingRepository.findById(id);
        var applicant = applicantRepository.findById(application.getApplicantId());
        var documents = documentRepository.findAllById(application.getDocumentIds());
        
        // Now have all needed data
    }
}
```

**Exception:** Entities WITHIN an aggregate can have object references.
```java
public class Order {  // Aggregate root
    private OrderId id;
    private List<OrderLine> orderLines;  // ✅ Full objects (within aggregate)
    
    // OrderLine is not an aggregate root, it's an entity within Order
}
```

---

### Rule 4: Update One Aggregate Per Transaction

**Consistency Boundary:** Aggregate = transaction boundary.

**Pattern:** If updating multiple aggregates, use eventual consistency (domain events).

**Example (WRONG - Two Aggregates, One Transaction):**
```java
@Transactional
public void approveOnboarding(OnboardingId id) {
    var onboarding = onboardingRepository.findById(id);
    onboarding.approve();  // Aggregate 1
    
    var account = accountRepository.create(onboarding.getApplicantId());
    account.activate();    // Aggregate 2
    
    // ❌ WRONG: Two aggregates in one transaction = tight coupling!
}
```

**Example (CORRECT - Eventual Consistency):**
```java
@Transactional
public void approveOnboarding(OnboardingId id) {
    var onboarding = onboardingRepository.findById(id);
    onboarding.approve();  // Aggregate 1
    onboardingRepository.save(onboarding);
    
    // Publish event (other contexts listen and react)
    eventPublisher.publish(new OnboardingApprovedEvent(
        onboarding.getId(),
        onboarding.getApplicantId()
    ));
    
    // ✅ CORRECT: One aggregate per transaction
}

// In Account Management Context:
@EventListener
public void onOnboardingApproved(OnboardingApprovedEvent event) {
    var account = accountRepository.create(event.getApplicantId());
    account.activate();  // Aggregate 2 (separate transaction)
    accountRepository.save(account);
}
```

**Benefits:**
- No distributed transactions (complex, error-prone)
- Loose coupling (contexts independent)
- Better performance (smaller transactions)
- Better scalability (no cross-aggregate locking)

**Trade-off:** Eventual consistency (account created AFTER onboarding approved, not immediately).

---

## Aggregate Identification Heuristics

**How do you identify aggregates?** Look for:

1. **Consistency Boundaries**
   - What data must be consistent at all times?
   - What business rules must always hold true?
   - Example: Order total = sum of line items (Order aggregate includes OrderLines)

2. **Lifecycle Dependencies**
   - What objects are created together?
   - What objects are destroyed together?
   - Example: Order and OrderLines created together → same aggregate

3. **Transactional Boundaries**
   - What objects must change together in one transaction?
   - Example: Transferring money: debit one account, credit another → two aggregates, two transactions (eventual consistency)

4. **Performance Considerations**
   - How often is data accessed?
   - How much data are we loading?
   - Example: Customer and Transactions → transactions rarely needed, separate aggregate

### Example: Are Documents Part of Customer Aggregate?

**Option 1: Customer includes Documents (Same Aggregate)**
```java
public class Customer {
    private CustomerId id;
    private List<Document> documents;  // Full objects
    
    public Result<Void> complete Onboarding() {
        // Invariant: Cannot complete without required documents
        if (!hasRequiredDocuments()) {
            return Result.failure("Missing required documents");
        }
        // ...
    }
}
```
**Pros:** Enforces consistency (onboarding requires documents)
**Cons:** Loading customer = loading all documents (performance hit)
**Use When:** Documents  must be verified BEFORE onboarding complete

---

**Option 2: Customer and Documents are Separate Aggregates**
```java
public class Customer {
    private CustomerId id;
    private List<DocumentId> documentIds;  // IDs only
}

public class Document {
    private DocumentId id;
    private CustomerId customerId;  // Foreign key
}
```
**Pros:** Better performance (load documents only when needed)
**Cons:** Eventual consistency (documents uploaded AFTER customer created)
**Use When:** Documents can be uploaded asynchronously

---

**Which to choose?** Depends on business requirements! (Ask domain experts)

```

### Tasks: Implement Aggregate Design Principles

- [ ] Create ADR document above (`docs/adrs/aggregate-design-principles.md`)
- [ ] Review with team (ensure everyone understands aggregate rules)
- [ ] For each aggregate in the system:
  - [ ] Document invariants (what business rules must hold?)
  - [ ] Document entities within aggregate
  - [ ] Document value objects within aggregate
  - [ ] Document references to other aggregates (IDs only!)
  - [ ] Document lifecycle (created → updated → destroyed)

### ArchUnit Rules: Enforce Aggregate Design

- [ ] Add to Phase 4 (ArchUnit section):

```java
// Rule: Aggregates reference others by ID only
@ArchTest
public static final ArchRule aggregates_reference_by_id =
    fields().that().areDeclaredInClassesThat().areAnnotatedWith(Aggregate.class)
            .and().haveRawType(resideInPackage("..domain.model.."))
            .should().haveRawType(assignableTo(matches(".*Id")))
            .because("Aggregates must reference other aggregates by ID only");

// Rule: Aggregate roots are only way to modify aggregate
@ArchTest
public static final ArchRule only_aggregate_root_has_public_setters =
    classes().that().resideInPackage("..domain.model..")
             .and().areNotAnnotatedWith(Aggregate.class)  // Entities within aggregate
             .should().haveOnlyPrivateConstructors()
             .andShould().notHavePublicMethods().that(PublicSetters.Condition())
             .because("Only aggregate root can modify aggregate state");
```

---

## Enhancement 2: Result Pattern for Domain Errors (Add to Phase 4)

**Location:** Insert before "Global Exception Handler" in Phase 4

### Problem: Exceptions for Domain Errors

**Anti-Pattern:**
```java
public void approveOnboarding(OnboardingId id) {
    if (riskScore > 70) {
        throw new OnboardingException("Risk too high");  // ❌ Exception for business rule
    }
    // ...
}
```

**Problems:**
- Exceptions are for exceptional circumstances (infrastructure failures, bugs)
- Domain errors are expected (business rules fail regularly)
- Exceptions = expensive (stack traces, performance)
- Exceptions = harder to test (try-catch everywhere)
- Exceptions = unclear API ("What errors can this method throw?")

### Solution: Result Pattern (Railway-Oriented Programming)

**Pattern:** Return errors as values, not exceptions.

```java
public record Result<T>(
    T value,
    List<DomainError> errors,
    boolean isSuccess
) {
    public static <T> Result<T> success(T value) {
        return new Result<>(value, List.of(), true);
    }
    
    public static <T> Result<T> failure(DomainError... errors) {
        return new Result<>(null, List.of(errors), false);
    }
    
    public static <T> Result<T> failure(String errorMessage) {
        return failure(new DomainError("DOMAIN_ERROR", errorMessage, Severity.ERROR));
    }
    
    public boolean isFailure() {
        return !isSuccess;
    }
    
    // Functional methods (Monad pattern)
    public <U> Result<U> map(Function<T, U> mapper) {
        return isSuccess ? success(mapper.apply(value)) : Result.failure(errors.toArray(new DomainError[0]));
    }
    
    public Result<T> flatMap(Function<T, Result<T>> mapper) {
        return isSuccess ? mapper.apply(value) : this;
    }
    
    public T orElse(T defaultValue) {
        return isSuccess ? value : defaultValue;
    }
    
    public T orElseThrow() {
        if (isFailure()) {
            throw new DomainException(errors);
        }
        return value;
    }
}

public record DomainError(String code, String message, Severity severity) {}

public enum Severity { INFO, WARNING, ERROR, CRITICAL }
```

### Usage: Domain Methods Return Result

```java
public class OnboardingApplication {
    
    public Result<Void> submit() {
        var errors = new ArrayList<DomainError>();
        
        // Validate business rules
        if (applicantAge.value() < 18) {
            errors.add(new DomainError("AGE_TOO_LOW", "Applicant must be 18+", ERROR));
        }
        
        if (status != OnboardingStatus.DRAFT) {
            errors.add(new DomainError("INVALID_STATUS", "Can only submit draft", ERROR));
        }
        
        if (!errors.isEmpty()) {
            return Result.failure(errors.toArray(new DomainError[0]));
        }
        
        // Update state
        this.status = OnboardingStatus.SUBMITTED;
        registerEvent(new OnboardingSubmittedEvent(this.id));
        
        return Result.success();
    }
    
    public Result<Void> approve() {
        if (riskScore.value() > 70) {
            return Result.failure("Risk score too high for automatic approval");
        }
        
        this.status = OnboardingStatus.APPROVED;
        registerEvent(new OnboardingApprovedEvent(this.id));
        
        return Result.success();
    }
}
```

### Usage: Application Service Handles Result

```java
@Service
public class OnboardingApplicationService {
    
    public Result<OnboardingId> submitOnboarding(SubmitOnboardingCommand command) {
        var onboarding = onboardingRepository.findById(command.onboardingId());
        
        var result = onboarding.submit();  // Returns Result<Void>
        
        if (result.isFailure()) {
            return Result.failure(result.errors().toArray(new DomainError[0]));
        }
        
        onboardingRepository.save(onboarding);
        
        return Result.success(onboarding.getId());
    }
}
```

### Usage: REST Controller Converts Result to HTTP Response

```java
@RestController
public class OnboardingController {
    
    @PostMapping("/onboarding/{id}/submit")
    public ResponseEntity<ApiResponse> submit(@PathVariable OnboardingId id) {
        var command = new SubmitOnboardingCommand(id);
        var result = onboardingService.submitOnboarding(command);
        
        if (result.isFailure()) {
            return ResponseEntity.badRequest().body(
                new ApiResponse(false, result.errors())
            );
        }
        
        return ResponseEntity.ok(new ApiResponse(true, result.value()));
    }
}
```

### Tasks: Implement Result Pattern

- [ ] Create `Result<T>` class in `shared-kernel` or `${context}-domain/common`
- [ ] Create `DomainError` record
- [ ] Create `Severity` enum
- [ ] Update all domain methods to return `Result<T>` (not void, not exceptions)
- [ ] Update application services to handle `Result`
- [ ] Update REST controllers to convert `Result` → HTTP status codes
  - `Result.success()` → 200 OK
  - `Result.failure(ERROR)` → 400 Bad Request  
  - `Result.failure(CRITICAL)` → 500 Internal Server Error (infrastructure failure)
- [ ] Document Result pattern (ADR)
- [ ] Create unit tests showing Result pattern usage

### Exception Hierarchy (Still Needed for Infrastructure Errors)

**Domain Exceptions (Rare!):**
```java
public class DomainException extends RuntimeException {
    private final List<DomainError> errors;
    // Use only when Result pattern cannot be used (e.g., constructor invariants)
}

public class AggregateNotFoundException extends DomainException {
    // Tried to load aggregate that doesn't exist
}

public class ConcurrencyException extends DomainException {
    // Optimistic locking failure (version mismatch)
}
```

**Application Exceptions:**
```java
public class ValidationException extends RuntimeException {
    // Input validation failure (DTO validation)
}

public class AuthorizationException extends RuntimeException {
    // User not allowed to perform operation
}
```

**Infrastructure Exceptions:**
```java
public class ExternalSystemException extends RuntimeException {
    // AWS API failed, third-party API timeout
}

public class DatabaseException extends RuntimeException {
    // Database connection failure
}
```

### Tasks: Exception Hierarchy

- [ ] Create exception hierarchy above
- [ ] Document when to use exceptions vs Result:
  - **Use Result:** Expected domain errors (business rules fail)
  - **Use Exceptions:** Unexpected infrastructure errors (AWS down, DB connection lost)
- [ ] Update global exception handler (Phase 4) to handle both patterns

---

## Enhancement 3: Saga Pattern for Distributed Workflows (Add to Phase 11)

**Location:** Insert after "Step Functions" section in Phase 11

### Problem: Distributed Transactions Across Aggregates

**Scenario:** Customer onboarding spans multiple aggregates:
1. Create customer (Customer aggregate)
2. Upload documents (Document aggregate)
3. Verify identity (Verification aggregate)
4. Create account (Account aggregate)

**Problem:** If step 4 fails, how do we rollback steps 1-3?

**WRONG Solution:** Distributed transaction (two-phase commit)
- Complex, brittle, slow
- Not supported by most cloud services (DynamoDB, S3, external APIs)

**CORRECT Solution:** Saga pattern (compensating transactions)

### Saga Pattern: Choreography vs Orchestration

### Option 1: Choreography (Event-Driven)

Each aggregate listens to events and decides next step.

```
OnboardingService: Customer created
  → Publishes: CustomerCreatedEvent
  
DocumentService: Listens to CustomerCreatedEvent
  → Uploads documents
  → Publishes: DocumentsUploadedEvent
  
VerificationService: Listens to DocumentsUploadedEvent
  → Verifies identity
  → Publishes: IdentityVerifiedEvent (success) OR IdentityVerificationFailedEvent (failure)
  
AccountService: Listens to IdentityVerifiedEvent
  → Creates account
  → Publishes: AccountCreatedEvent
  
... OR ...

DocumentService: Listens to IdentityVerificationFailedEvent
  → Deletes documents (compensating transaction)
  
OnboardingService: Listens to IdentityVerificationFailedEvent  
  → Deletes customer (compensating transaction)
```

**Pros:**
- Simple (no central coordinator)
- Loosely coupled (services don't know about each other)

**Cons:**
- Hard to understand (workflow scattered across services)
- Hard to debug (no single place to see workflow state)
- Cyclic dependencies risk (A listens to B, B listens to A → loop)

---

### Option 2: Orchestration (Saga Coordinator)

Central coordinator tells each service what to do.

```
OnboardingSaga (Coordinator):
  1. Execute: CreateCustomerCommand
     → Success? Continue
     → Failure? Abort saga
  
  2. Execute: UploadDocumentsCommand
     → Success? Continue
     → Failure? Compensate: DeleteCustomerCommand
  
  3. Execute: VerifyIdentityCommand
     → Success? Continue
     → Failure? Compensate: DeleteDocumentsCommand, DeleteCustomerCommand
  
  4. Execute: CreateAccountCommand
     → Success? Saga complete!
     → Failure? Compensate: DeleteVerificationCommand, DeleteDocumentsCommand, DeleteCustomerCommand
```

**Pros:**
- Clear workflow (all steps in one place)
- Easy to debug (saga state visible)
- Easier to add steps (just update coordinator)

**Cons:**
- Central coordinator (single point of failure?)
- More complex initial setup

**Recommendation:** Use orchestration (AWS Step Functions) for complex workflows.

### Implementation: Saga with AWS Step Functions

**Step 1: Define Saga State Machine**

```json
{
  "Comment": "Customer Onboarding Saga",
  "StartAt": "CreateCustomer",
  "States": {
    "CreateCustomer": {
      "Type": "Task",
      "Resource": "arn:aws:lambda:REGION:ACCOUNT:function:CreateCustomerFunction",
      "Catch": [{
        "ErrorEquals": ["States.ALL"],
         "Next": "SagaFailed"
      }],
      "Next": "UploadDocuments"
    },
    "UploadDocuments": {
      "Type": "Task",
      "Resource": "arn:aws:lambda:REGION:ACCOUNT:function:UploadDocumentsFunction",
      "Catch": [{
        "ErrorEquals": ["States.ALL"],
        "Next": "CompensateCustomer"
      }],
      "Next": "VerifyIdentity"
    },
    "VerifyIdentity": {
      "Type": "Task",
      "Resource": "arn:aws:lambda:REGION:ACCOUNT:function:VerifyIdentityFunction",
      "Catch": [{
        "ErrorEquals": ["States.ALL"],
        "Next": "CompensateDocuments"
      }],
      "Next": "CreateAccount"
    },
    "CreateAccount": {
      "Type": "Task",
      "Resource": "arn:aws:lambda:REGION:ACCOUNT:function:CreateAccountFunction",
      "Catch": [{
        "ErrorEquals": ["States.ALL"],
        "Next": "CompensateVerification"
      }],
      "Next": "SagaComplete"
    },
    "CompensateVerification": {
      "Type": "Task",
      "Resource": "arn:aws:lambda:REGION:ACCOUNT:function:DeleteVerificationFunction",
      "Next": "CompensateDocuments"
    },
    "CompensateDocuments": {
      "Type": "Task",
      "Resource": "arn:aws:lambda:REGION:ACCOUNT:function:DeleteDocumentsFunction",
      "Next": "CompensateCustomer"
    },
    "CompensateCustomer": {
      "Type": "Task",
      "Resource": "arn:aws:lambda:REGION:ACCOUNT:function:DeleteCustomerFunction",
      "Next": "SagaFailed"
    },
    "SagaComplete": {
      "Type": "Succeed"
    },
    "SagaFailed": {
      "Type": "Fail",
      "Error": "SagaExecutionFailed",
      "Cause": "One or more steps failed, compensations executed"
    }
  }
}
```

**Step 2: Implement Lambda Functions** (or call REST APIs)

```java
// CreateCustomerFunction (Lambda)
public class CreateCustomerFunction implements RequestHandler<CreateCustomerInput, CreateCustomerOutput> {
    
    @Override
    public CreateCustomerOutput handleRequest(CreateCustomerInput input, Context context) {
        try {
            var command = new CreateCustomerCommand(input.getName(), input.getAge());
            var result = customerService.createCustomer(command);
            
            if (result.isFailure()) {
                throw new CustomerCreationException(result.errors());
            }
            
            return new CreateCustomerOutput(result.value().getId());
        } catch (Exception e) {
            // Saga will catch exception and execute compensations
            throw new RuntimeException("Failed to create customer", e);
        }
    }
}

// DeleteCustomerFunction (Compensation)
public class DeleteCustomerFunction implements RequestHandler<DeleteCustomerInput, Void> {
    
    @Override
    public Void handleRequest(DeleteCustomerInput input, Context context) {
        customerService.deleteCustomer(input.getCustomerId());
        return null;
    }
}
```

**Step 3: Execute Saga from Application Service**

```java
@Service
public class OnboardingOrchestrationService {
    
    private final SFNClient stepFunctions;
    private final String sagaStateMachineArn;
    
    public void startOnboardingSaga(StartOnboardingCommand command) {
        var input = new SagaInput(
            command.getName(),
            command.getAge(),
            command.getDocuments()
        );
        
        var request = StartExecutionRequest.builder()
            .stateMachineArn(sagaStateMachineArn)
            .input(toJson(input))
            .build();
        
        var response = stepFunctions.startExecution(request);
        
        // Store execution ARN to track saga progress
        sagaRepository.save(new SagaExecution(
            response.executionArn(),
            command.getApplicantId(),
            SagaStatus.RUNNING
        ));
    }
    
    // Webhook: Step Functions calls this when saga completes/fails
    @PostMapping("/onboarding/saga/callback")
    public void sagaCallback(@RequestBody SagaCallbackPayload payload) {
        if (payload.getStatus() == SagaStatus.SUCCEEDED) {
            // Saga completed successfully
            eventPublisher.publish(new OnboardingCompletedEvent(payload.getApplicantId()));
        } else {
            // Saga failed (after compensations)
            eventPublisher.publish(new OnboardingFailedEvent(payload.getApplicantId(), payload.getError()));
        }
    }
}
```

### Tasks: Implement Saga Pattern

- [ ] Create `docs/adrs/saga-pattern.md` (orchestration vs choreography decision)
- [ ] Identify long-running workflows that span multiple aggregates
  - [ ] Customer onboarding (customer + documents + verification + account)
  - [ ] Document lifecycle (upload → verify → approve → archive)
  - [ ] [Add more based on Day 1 requirements...]
- [ ] For each saga:
  - [ ] Design saga state machine (steps, compensations)
  - [ ] Implement saga steps (Lambda functions or REST API calls)
  - [ ] Implement compensating transactions (rollback steps)
  - [ ] Deploy saga to AWS Step Functions (Terraform)
  - [ ] Test saga happy path (all steps succeed)
  - [ ] Test saga failure scenarios (each step fails → compensations execute)
- [ ] Create SagaRepository to track saga executions
- [ ] Create saga dashboard (visualize running/failed sagas)
- [ ] Document saga pattern for team (knowledge sharing)

---

## Enhancement 4: Compliance as Bounded Context (Add to Phase 12)

**Location:** Replace "FICA/POPIA Compliance" section in Phase 12

### Compliance Bounded Context Strategy

**Problem:** Compliance is complex domain knowledge
- FICA regulations (KYC, risk assessment, record retention)
- POPIA regulations (data privacy, consent, right-to-be-forgotten)
- Changes frequently (regulatory updates)
- Requires domain experts (compliance team, legal team)

**Solution:** Create separate Compliance bounded context

### Context Structure

```
compliance-context/
  compliance-domain/
    - ComplianceCheck aggregate
    - AuditLog aggregate
    - ConsentRecord aggregate
    - RiskAssessment value object
    - ComplianceRule value object
  compliance-application/
    - CheckComplianceCommand
    - AuditEventCommand
    - GrantConsentCommand
  compliance-infrastructure/
    - ComplianceCheckRepository
    - AuditLogRepository
    - ConsentRepository
  compliance-boot/
    - ComplianceApplication.java
```

### Integration: Onboarding Context → Compliance Context

**Event-Driven Integration (Preferred):**

```java
// Onboarding Context publishes event
public class OnboardingApplication {
    public Result<Void> submit() {
        // ... business logic ...
        registerEvent(new OnboardingSubmittedEvent(
            this.id,
            this.applicantId,
            this.riskFactors
        ));
        return Result.success();
    }
}

// Compliance Context listens and reacts
@EventListener
public class ComplianceEventHandler {
    
    @Async
    public void onOnboardingSubmitted(OnboardingSubmittedEvent event) {
        var command = new CheckComplianceCommand(
            event.getOnboardingId(),
            event.getApplicantId(),
            event.getRiskFactors()
        );
        
        complianceService.checkCompliance(command);
        
        // Publishes ComplianceCheckCompletedEvent
    }
}

// Onboarding Context listens to compliance result
@EventListener
public class OnboardingEventHandler {
    
    @Async
    public void onComplianceCheckCompleted(ComplianceCheckCompletedEvent event) {
        var onboarding = onboardingRepository.findById(event.getOnboardingId());
        
        if (event.isPassed()) {
            onboarding.markCompliant();
        } else {
            onboarding.markNonCompliant(event.getReasons());
        }
        
        onboardingRepository.save(onboarding);
    }
}
```

### Anti-Corruption Layer: FICA/POPIA Models

Compliance context has its own models (not shared with onboarding):

```java
// Compliance Context Domain Model
public class ComplianceCheck {
    private ComplianceCheckId id;
    private OnboardingId onboardingId;  // Reference only (not full onboarding object)
    private List<ComplianceRule> rules;
    private ComplianceStatus status;
    private List<ComplianceViolation> violations;
    
    public Result<Void> execute() {
        var violations = new ArrayList<ComplianceViolation>();
        
        for (var rule : rules) {
            if (!rule.isSatisfied()) {
                violations.add(new ComplianceViolation(rule, rule.getReason()));
            }
        }
        
        if (violations.isEmpty()) {            this.status = ComplianceStatus.PASSED;
            registerEvent(new ComplianceCheckPassedEvent(this.id, this.onboardingId));
        } else {
            this.status = ComplianceStatus.FAILED;
            this.violations = violations;
            registerEvent(new ComplianceCheckFailedEvent(this.id, this.onboardingId, violations));
        }
        
        return Result.success();
    }
}
```

### Tasks: Compliance Bounded Context

- [ ] Create compliance-context modules (domain, application, infrastructure, boot)
- [ ] Define Compliance domain model:
  - [ ] ComplianceCheck aggregate (FICA checks, POPIA checks)
  - [ ] AuditLog aggregate (immutable audit trail)
  - [ ] ConsentRecord aggregate (POPIA consent management)
  - [ ] RiskAssessment value object (FICA risk scoring)
  - [ ] ComplianceRule interface (extensible rules)
- [ ] Create compliance rules (loaded from configuration):
  - [ ] FICA rules: age >= 18, valid ID, proof of address, risk assessment
  - [ ] POPIA rules: consent granted, data encrypted, retention policy
- [ ] Integrate with onboarding context (domain events)
- [ ] Create compliance dashboard (view compliance status)
- [ ] Document compliance context (ubiquitous language, context map)

### POPIA Right-to-be-Forgotten

```java
// Compliance Domain Service
public class DataErasureService {
    
    public Result<Void> eraseCustomerData(CustomerId customerId, ErasureRequest request) {
        // 1. Check if erasure allowed (FICA 5-year retention?)
        var retentionCheck = retentionPolicy.canErase(customerId);
        if (!retentionCheck.isAllowed()) {
            return Result.failure("Cannot erase: FICA retention period not expired");
        }
        
        // 2. Anonymize customer data (keep audit trail, remove PII)
        customerAnonymizer.anonymize(customerId);
        
        // 3. Publish CustomerDataErasedEvent (other contexts react)
        eventPublisher.publish(new CustomerDataErasedEvent(customerId, request.getReason()));
        
        // 4. Log audit event (compliance requirement)
        auditLog.record(new DataErasureAuditEvent(customerId, request.getRequestedBy(), ZonedDateTime.now()));
        
        return Result.success();
    }
}

// Other contexts listen and erase their data
@EventListener
public void onCustomerDataErased(CustomerDataErasedEvent event) {
    // Document Context: Delete all documents
    documentService.deleteAllDocuments(event.getCustomerId());
    
    // Account Context: Close accounts
    accountService.closeAccounts(event.getCustomerId());
}
```

### Tasks: Right-to-be-Forgotten

- [ ] Create DataErasureService in compliance context
- [ ] Implement anonymization strategy (replace PII with placeholder values)
- [ ] Create CustomerDataErasedEvent
- [ ] Update all contexts to listen and erase their data
- [ ] Create data erasure dashboard (track erasure requests)
- [ ] Document data erasure process (ADR)

---

## Estimated Task Counts

- **Enhancement 1 (Aggregate Design):** 20 tasks
- **Enhancement 2 (Result Pattern):** 15 tasks
- **Enhancement 3 (Saga Pattern):** 20 tasks
- **Enhancement 4 (Compliance Bounded Context):** 25 tasks

**Total: 80 tasks**

---

## Integration with Existing Checklist

**Recommended approach:**
1. Insert Phase 0.5 (Bounded Contexts) between Phase 0 and Phase 1
2. Enhance Phase 2 (Database) with Aggregate Design Guidance
3. Enhance Phase 4 (Exceptions) with Result Pattern
4. Enhance Phase 11 (Workflows) with Saga Pattern
5. Replace Phase 12 (Compliance) with Bounded Context approach

**New checklist size:** 1132 (current) + 85 (Phase 0.5) + 80 (enhancements) = **1297 tasks**

---

Good luck with your DDD journey! 🚀

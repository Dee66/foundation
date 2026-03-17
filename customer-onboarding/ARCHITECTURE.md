# Architecture Rules — customer-onboarding

This project follows **hexagonal architecture** (also known as ports-and-adapters).
The architecture is enforced at build time by 18 ArchUnit rules in
`src/test/java/com/acmebank/onboarding/architecture/HexagonalArchitectureTest.java`.

---

## Layer Dependencies

```
┌─────────────────────────────────────────────────────────┐
│  Infrastructure  (adapters, controllers, JPA, REST)     │
│       ↓  implements ports                               │
│  Application     (use cases, orchestration)             │
│       ↓  uses domain model                             │
│  Domain          (entities, value objects, port ifaces) │
└─────────────────────────────────────────────────────────┘
```

- **Domain** layer has NO dependencies on Application or Infrastructure
- **Application** depends only on Domain (ports + value objects)
- **Infrastructure** implements domain ports, may use Spring annotations

---

## Package Structure

| Package | Contents | Rules |
|---------|----------|-------|
| `domain.model` | Entities and aggregates | No framework annotations |
| `domain.valueobject` | Immutable value objects | No framework annotations |
| `domain.port.incoming` | Input port interfaces | Interfaces only |
| `domain.port.outgoing` | Output port interfaces | Interfaces only |
| `application.usecase` | Use case implementations | No direct infra access |
| `application.service` | Application services | Orchestration only |
| `infrastructure.adapter.incoming` | REST controllers, consumers | Spring MVC allowed |
| `infrastructure.adapter.outgoing` | DB adapters, HTTP clients | JPA/Spring allowed |
| `infrastructure.config` | Spring configuration | `@Configuration` only here |

---

## Naming Conventions

- Input ports end with `Port` — e.g., `IdentityVerificationPort`
- Output ports end with `Port` — e.g., `CustomerRepository`
- Use cases end with `UseCase` — e.g., `VerifyCustomerIdentityUseCase`
- Adapters end with `Adapter` or `Controller` — e.g., `RestIdentityAdapter`, `CustomerController`
- Value objects end with descriptive nouns — e.g., `SouthAfricanId`, `RiskScore`

---

## Spring Annotation Rules

- `@Component`, `@Service`, `@Repository` **only in infrastructure** packages
- Domain and application layers are **framework-free** (ArchUnit rule enforced)
- **Constructor injection only** — `@Autowired` field injection is forbidden
- `@Transactional` only on infrastructure adapters, never on domain services

---

## Layer Dependency Rules (18 total)

1. Domain classes do not import from `org.springframework`
2. Domain classes do not import from `javax.persistence` / `jakarta.persistence`
3. Domain classes do not import from application or infrastructure packages
4. Application classes do not import from infrastructure packages
5. Application classes do not import from `org.springframework` (except `@Transactional` in services)
6. Port interfaces in `domain.port.incoming` contain only interface declarations
7. Port interfaces in `domain.port.outgoing` contain only interface declarations
8. Value objects in `domain.valueobject` are immutable (no setters)
9. Use cases in `application.usecase` implement exactly one input port
10. Adapters in `infrastructure.adapter.incoming` implement an input port
11. Adapters in `infrastructure.adapter.outgoing` implement an output port
12. `@Controller` / `@RestController` only in `infrastructure.adapter.incoming`
13. `@Repository` only in `infrastructure.adapter.outgoing`
14. No circular dependencies between packages
15. No class in domain layer extends a JPA `@Entity` superclass from infra
16. Configuration classes (`@Configuration`) only in `infrastructure.config`
17. Test classes for domain only use JUnit 5 + AssertJ (no Spring context loading)
18. Integration tests are annotated with `@SpringBootTest`

---

## Common Violations to Avoid

1. Importing `org.springframework.*` in domain layer — use plain Java interfaces
2. Using `@Autowired` on fields — always use constructor injection
3. Putting business logic in controllers — delegate to use cases
4. Domain objects depending on JPA annotations — keep domain POJO
5. Application services calling infrastructure classes directly — go through ports

---

## Testing Strategy

| Test Type | Location | Rule |
|-----------|----------|------|
| Unit (domain) | `domain/**/*Test.java` | JUnit 5 + AssertJ only, no Spring |
| Unit (application) | `application/**/*Test.java` | Mockito for port stubs |
| Integration | `infrastructure/**/*IT.java` | `@SpringBootTest`, Testcontainers |
| Architecture | `architecture/*Test.java` | ArchUnit — enforces all 18 rules |

---

## Build Quality Gates

The build runs these gates via `mvn clean verify`:

| Gate | Tool | Threshold |
|------|------|-----------|
| Code style | Spotless (Google Java Format) | Zero violations |
| Architecture | ArchUnit | 18 rules, zero violations |
| Bug detection | SpotBugs | Zero HIGH/MEDIUM |
| PMD | PMD | Custom ruleset, zero violations |
| Coverage | JaCoCo | 90% line + branch coverage |
| Tests | Surefire | 509 tests, zero failures |

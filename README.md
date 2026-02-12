# Acmebank Bank - Customer Onboarding Backend

Backend scaffolding for Acmebank Bank's customer onboarding system. Hexagonal architecture, banking-grade security, and modern Java.

## Architecture

- **Style**: Hexagonal (Ports & Adapters)
- **Language**: Java 21 (virtual threads, records, pattern matching)
- **Framework**: Spring Boot 3.4.2
- **Database**: PostgreSQL 15+ (H2 for tests)
- **Cloud**: AWS (af-south-1 for POPIA compliance)
- **CI/CD**: GitHub Actions

## Project Structure

```
customer-onboarding/
├── src/main/java/com/acmebank/onboarding/
│   ├── api/                       # API versioning infrastructure
│   ├── application/port/out/      # Output port interfaces (SecretsClient)
│   ├── domain/model/              # Base entity, soft delete
│   ├── exception/                 # Exception handling scaffolding
│   ├── infrastructure/
│   │   ├── config/                # Security headers, CORS, JPA auditing, AWS
│   │   ├── logging/               # PII masking converter
│   │   ├── persistence/           # JPA repository scaffolding
│   │   ├── security/              # AWS Secrets Manager adapter
│   │   ├── validation/            # SA ID, phone, image, document validators
│   │   └── web/                   # Correlation ID, request logging, exception handler
│   ├── security/                  # Security annotations (PII marking)
│   └── validation/                # Validation annotations and groups
├── src/test/                      # 213 tests (JUnit 5 + AssertJ)
├── docker-compose.yml             # PostgreSQL, LocalStack, pgAdmin
├── Dockerfile                     # 3-stage jlink build
└── pom.xml
docs/
├── mental_model.md                # Source of truth for repo state
├── checklist.md                   # Implementation checklist
├── CHANGELOG.md                   # Version history
├── adr/                           # Architecture Decision Records (6 pending)
├── security/                      # OWASP, encryption, code review
├── compliance/                    # Data retention policy
├── development/                   # Database access, dependency policy
└── operations/                    # Runbook, troubleshooting
```

## Quick Start

### Prerequisites
- Java 21
- Maven 3.8+
- Docker & Docker Compose

### Build & Test
```bash
cd customer-onboarding
mvn clean verify
```

### Run Locally
```bash
docker compose up -d   # Start PostgreSQL + LocalStack
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Current Phase

**Phase 0 (Prerequisites & Team Setup)** — infrastructure scaffolding only.

No business logic, domain entities, API endpoints, or database schema until Day 1 requirements are gathered. See [AGENTS.md](AGENTS.md) for decision framework.

## Documentation

| Document | Purpose |
|----------|---------|
| [mental_model.md](docs/mental_model.md) | Source of truth — read before every session |
| [checklist.md](docs/checklist.md) | Implementation task tracking |
| [CHANGELOG.md](docs/CHANGELOG.md) | What changed and when |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | C4 architecture diagrams |
| [ADRs](docs/adr/) | Architecture decisions (all pending Day 1) |
| [CODING_STANDARDS.md](docs/CODING_STANDARDS.md) | Java/Spring conventions |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Dev environment setup |
| [ONBOARDING.md](docs/ONBOARDING.md) | New team member guide |

## Technology Stack

| Category | Technology | Purpose |
|----------|-----------|---------|
| Language | Java 21 | Virtual threads, records, pattern matching |
| Framework | Spring Boot 3.4.2 | Enterprise framework |
| Database | PostgreSQL 15+ | ACID transactions, JSON support |
| Object Storage | AWS S3 | Document storage (af-south-1) |
| Secrets | AWS Secrets Manager | Credential management |
| Container | Docker (3-stage jlink) | Minimal runtime image |
| CI/CD | GitHub Actions | 4 quality gates |
| Testing | JUnit 5 + AssertJ | 213 tests, JaCoCo coverage |

## Security & Compliance

- **FICA**: Identity/address verification hooks, 5-year retention
- **POPIA**: Data residency (af-south-1), PII masking in logs, encryption at rest
- **OWASP**: Top 10 mitigations documented, security headers configured
- **Secrets**: AWS Secrets Manager with caching, no hardcoded credentials

## Key Principles

**DO**: Infrastructure, patterns, frameworks, compliance hooks
**DON'T**: Business logic, domain models, API contracts, database schema (until Day 1)

See [AGENTS.md](AGENTS.md) for the full decision framework.

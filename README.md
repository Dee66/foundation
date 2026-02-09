# Acmebank Bank - Customer Onboarding Backend

Backend scaffolding for Acmebank Bank's customer onboarding system. Built with Domain-Driven Design (DDD), hexagonal architecture, and modern Java.

## 🎯 Project Goal

Create production-ready backend scaffolding for a customer onboarding system that:
- ✅ Validates photo uploads (prevents "fridge photos"!)
- ✅ Complies with FICA/POPIA regulations (South African banking law)
- ✅ Scales to handle 10,000+ applications/day
- ✅ Provides flexible abstractions for evolving requirements

## 🏗️ Architecture

- **Architecture Style**: Hexagonal (Ports & Adapters) + Domain-Driven Design (DDD)
- **Language**: Java 21 (virtual threads for 10x I/O concurrency)
- **Framework**: Spring Boot 3.2+ LTS
- **Database**: PostgreSQL 15+
- **Cloud**: AWS (ECS Fargate, RDS, S3, Rekognition, Lambda, Step Functions)
- **IaC**: Terraform

## 📁 Project Structure

```
acmebank-onboarding/
├── docs/                          # All documentation
│   ├── ddd-review.md             # Comprehensive DDD quality assessment
│   ├── phase-0.5-bounded-contexts.md  # Strategic DDD foundation
│   ├── ddd-enhancements.md       # Tactical DDD patterns
│   ├── DDD-VISUAL-REFERENCE.md   # Quick visual references
│   └── EXECUTIVE-SUMMARY.md      # Action plan and next steps
├── checklist.md                  # 1100+ task implementation checklist
├── update-progress.ps1           # Progress tracking (Windows)
├── update-progress.sh            # Progress tracking (Unix)
└── README.md                     # This file

# Future structure (after Day 1):
├── onboarding-context/           # Customer Onboarding bounded context
│   ├── onboarding-domain/        # Pure domain logic (NO Spring!)
│   ├── onboarding-application/   # Use cases, commands, queries
│   ├── onboarding-infrastructure/ # Spring, JPA, AWS adapters
│   └── onboarding-boot/          # Spring Boot application
├── document-context/             # Document Management bounded context
├── compliance-context/           # FICA/POPIA Compliance bounded context
└── shared-kernel/                # Shared value objects (minimal)
```

## 🚀 Quick Start

### Prerequisites
- Java 21 (SDKMAN or direct download)
- PostgreSQL 15+ (local or Docker)
- Docker & Docker Compose (for local AWS services via LocalStack)
- Git
- Maven or Gradle

### Running Progress Tracker

**Windows (PowerShell):**
```powershell
# Allow script execution (one-time)
Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned

# Run progress tracker
.\update-progress.ps1
```

**Unix/Linux/Mac (Bash):**
```bash
chmod +x update-progress.sh
./update-progress.sh
```

### Implementation Plan

**[Start here: checklist.md](checklist.md)** - 1100+ tasks across 20 phases

**Key phases:**
1. **Phase 0**: Team setup (git workflow, API contracts, standards)
2. **Phase 0.5**: Bounded contexts (strategic DDD - wait for Day 1 requirements!)
3. **Phase 1**: Project foundation (Spring Boot, module structure)
4. **Phase 2-5**: Core infrastructure (database, threading, exceptions, security)
5. **Phase 6-7**: Document storage + photo validation (solves fridge problem!)
6. **Phase 8-11**: Events, APIs, workflows
7. **Phase 12-13**: Compliance, observability
8. **Phase 14-18**: Testing, deployment, CI/CD
9. **Phase 19-20**: Domain patterns, performance

## 📚 Documentation

### For Planning & Design
- **[EXECUTIVE-SUMMARY.md](docs/EXECUTIVE-SUMMARY.md)** - Start here! Action plan for Day 1
- **[ddd-review.md](docs/ddd-review.md)** - Phase-by-phase DDD quality review
- **[DDD-VISUAL-REFERENCE.md](docs/DDD-VISUAL-REFERENCE.md)** - Diagrams and quick patterns

### For Implementation
- **[checklist.md](checklist.md)** - Comprehensive task breakdown
- **[phase-0.5-bounded-contexts.md](docs/phase-0.5-bounded-contexts.md)** - Bounded context workshop guide
- **[ddd-enhancements.md](docs/ddd-enhancements.md)** - Aggregate design, Result pattern, Saga pattern

## 🎯 Day 1 Action Plan (Wednesday)

### Morning: Requirements Gathering
1. Meet with product team (understand onboarding requirements)
2. Meet with compliance team (understand FICA/POPIA requirements)
3. Review current system (what's broken? what works?)

### Afternoon: Bounded Context Workshop (CRITICAL!)
4. Facilitate bounded context identification (2-3 hours with domain experts)
5. Create context map (how do contexts integrate?)
6. Define ubiquitous language (terms domain experts use)

### Evening: Update Checklist
7. Update checklist.md with ACTUAL bounded contexts (not candidates!)
8. Prioritize phases based on primary bounded context
9. Share with team for alignment

**See [EXECUTIVE-SUMMARY.md](docs/EXECUTIVE-SUMMARY.md) for detailed Day 1 plan**

## 🔑 Key Principles

### Scaffolding (What We're Building)
✅ Infrastructure, patterns, frameworks  
✅ Abstractions for uncertain tech choices  
✅ Compliance hooks (FICA/POPIA)  
✅ Natural code style (not AI-generated)  

### NOT Scaffolding (Wait for Requirements!)
❌ Business logic (too early)  
❌ Concrete domain models (emerge from requirements)  
❌ Business rules (emerge from requirements)  
❌ Over-engineering (YAGNI)  

### DDD Focus
✅ Bounded context structure (strategic DDD)  
✅ Aggregate patterns (tactical DDD)  
✅ Value object patterns  
✅ Domain event infrastructure  
✅ Repository patterns  
✅ Anti-corruption layer patterns  

## 🛠️ Technology Stack

| Category | Technology | Purpose |
|----------|-----------|---------|
| **Language** | Java 21 | Virtual threads, records, pattern matching |
| **Framework** | Spring Boot 3.2+ LTS | Enterprise framework, production-ready |
| **Database** | PostgreSQL 15+ | ACID transactions, JSON support |
| **Cache** | Redis | Session storage, rate limiting, distributed cache |
| **Message Queue** | AWS SNS/SQS | Event-driven integration between contexts |
| **Object Storage** | AWS S3 | Document storage (Cape Town region for POPIA) |
| **Face Verification** | AWS Rekognition | Biometric verification (liveness detection) |
| **Workflow** | AWS Step Functions | Long-running onboarding workflows |
| **Container** | Docker + ECS Fargate | Serverless containers (no EC2 management) |
| **IaC** | Terraform | Multi-cloud infrastructure as code |
| **CI/CD** | GitHub Actions | Automated testing and deployment |
| **Observability** | CloudWatch + Datadog | Logs, metrics, traces, alerts |

## 👥 Team

- **Backend**: 1 dev (you!) - owns entire backend
- **Total Team**: 4 devs (2 intermediate, 2 senior)
- **Timeline**: 6 months
- **Methodology**: Agile, 2-week sprints

## 📊 Progress Tracking

Run `update-progress.ps1` (Windows) or `update-progress.sh` (Unix) anytime to see:
- Current completion percentage with colorful progress bar
- Tasks completed vs remaining
- Next milestone target
- Last updated timestamp

Current progress is tracked in [checklist.md](checklist.md).

## 🔐 Security & Compliance

### FICA (Financial Intelligence Centre Act)
- Identity verification (ID document + biometric)
- Address verification (proof of residence)
- Risk assessment
- 5-year record retention

### POPIA (Protection of Personal Information Act)
- Consent management (opt-in, clear purpose)
- Data minimization (collect only what's needed)
- Secure storage (encryption at rest & transit)
- Data residency (Cape Town AWS region)
- Right to be forgotten (data erasure)
- Breach notification (72-hour window)

## 🎯 Success Metrics

### Technical
- ✅ Application starts in <30 seconds
- ✅ API response time p95 <200ms
- ✅ Load test: 10,000 applications/day sustained
- ✅ Test suite runs in <5 minutes
- ✅ Zero critical security vulnerabilities
- ✅ Code coverage >80%

### Business
- ✅ Photo validation rejects invalid images (no more fridges!)
- ✅ FICA compliance verified by legal
- ✅ POPIA compliance verified by legal
- ✅ Frontend team can develop against API mock
- ✅ Team can deploy to production in <10 minutes

## 🚨 Critical Problem Being Solved

**Current System Issue**: Accepts photos of FRIDGES instead of ID documents!

**Root Cause**: No image quality validation

**Solution**: Phase 6-7 implements comprehensive image validation:
1. Face detection (selfies must contain faces)
2. Document detection (IDs must contain rectangular documents)
3. Blur detection (reject blurry images)
4. Glare detection (reject images with excessive glare)
5. Resolution requirements (minimum 1280x720 for IDs)
6. AWS Rekognition for biometric verification

## 📞 Support

### Questions?
- **Architecture/DDD**: See [ddd-review.md](docs/ddd-review.md)
- **Day 1 Planning**: See [EXECUTIVE-SUMMARY.md](docs/EXECUTIVE-SUMMARY.md)
- **Visual References**: See [DDD-VISUAL-REFERENCE.md](docs/DDD-VISUAL-REFERENCE.md)
- **Implementation**: See [checklist.md](checklist.md)

### Resources
- **DDD Book**: "Domain-Driven Design Distilled" by Vaughn Vernon (4-hour read)
- **Spring Boot Docs**: https://docs.spring.io/spring-boot/docs/current/reference/html/
- **AWS Well-Architected**: https://aws.amazon.com/architecture/well-architected/

---

**Built with ❤️ for Acmebank Bank | Starting February 2026**

Good luck! 🚀🏦

# Contributing to Customer Onboarding System

## Branching Strategy

We use **trunk-based development** with short-lived feature branches:

- `main` - production-ready code, protected branch
- `feature/*` - feature development (2-3 days max)  
- `fix/*` - bug fixes (1 day max)

### Branch Protection Rules
- Require pull request reviews (minimum 1 approval)
- Require CI pipeline to pass
- No force pushes to `main`
- PR must be up to date with `main` before merging

## Commit Message Convention

We follow [Conventional Commits](https://www.conventionalcommits.org/):

**Format**: `<type>(<scope>): <subject>`

**Types**:
- `feat`: New feature
- `fix`: Bug fix
- `docs`: Documentation changes
- `refactor`: Code restructuring without behavior change
- `test`: Adding or updating tests
- `chore`: Build process, tooling, dependencies

**Examples**:
```
feat(api): add photo upload endpoint
fix(validation): correct ID number format validation
docs(adr): add ADR-001 module structure decision
refactor(service): extract validation logic to separate class
test(integration): add testcontainers for PostgreSQL
chore(deps): upgrade Spring Boot to 3.2.4
```

## Pull Request Process

1. **Create branch** from `main`:
   ```bash
   git checkout -b feature/short-description
   ```

2. **Make changes** following coding standards

3. **Run tests** locally:
   ```bash
   mvn clean verify
   ```

4. **Create PR** using template

5. **Address review feedback** within 24 hours

6. **Squash and merge** after approval

### PR Review Checklist
- [ ] Code follows coding standards
- [ ] Tests added/updated (90% coverage maintained)
- [ ] Documentation updated (README, ADRs, Javadoc)
- [ ] No sensitive data (secrets, PII) in code
- [ ] Security considerations addressed
- [ ] Performance implications considered
- [ ] Backward compatibility maintained (or migration plan documented)

### Review Turnaround SLA
- **Standard PRs**: 24 hours
- **Urgent fixes**: 4 hours (mark with `urgent` label)
- **RFC PRs**: 48 hours (for architectural decisions)

## Architecture Decision Records (ADRs)

Significant architectural decisions are documented as ADRs in the `docs/adr/` directory.

**When to create an ADR**:
- Choosing between technology alternatives
- Defining system boundaries
- Establishing conventions or standards
- Making trade-offs that impact multiple teams

**ADR Process**:
1. Number sequentially (ADR-001, ADR-002, etc.)
2. Document context, options considered, and trade-offs
3. Propose ADR in PR
4. Get team consensus
5. Update status: Proposed → Accepted/Rejected/Superseded

**Pending decisions**: ADR-001 (module structure), ADR-003 (domain model), ADR-004 (async scope), ADR-005 (authentication)

## Development Setup

### Prerequisites
- JDK 21 (download from https://adoptium.net/)
- Maven 3.8+ (or use `mvn` directly)
- Docker (for local PostgreSQL and integration tests)
- Git

### Local Development
```bash
# Clone repository
git clone https://github.com/acmebank/customer-onboarding.git
cd customer-onboarding

# Build project
mvn clean install

# Run application (requires PostgreSQL running)
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# Run tests
mvn test

# Or use Makefile shortcuts
make build
make test
make run
```

### Environment Variables
- `DATABASE_URL` - Database JDBC URL (default: `jdbc:postgresql://localhost:5432/onboarding`)
- `DATABASE_USERNAME` - Database username
- `DATABASE_PASSWORD` - Database password (required)

## Questions?

Contact the team lead or post in #customer-onboarding Slack channel.

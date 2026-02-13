# ============================================================================
# Makefile — Acmebank Customer Onboarding
# ============================================================================
# Common commands for development. Run `make help` for available targets.
# ============================================================================

.DEFAULT_GOAL := help
SHELL := /bin/bash

# ---------------------------------------------------------------------------
# Build & Test
# ---------------------------------------------------------------------------

.PHONY: build
build: ## Full build: compile, test, coverage, format, static analysis
	cd customer-onboarding && mvn clean verify

.PHONY: test
test: ## Run all tests (JaCoCo enforced at 80%)
	cd customer-onboarding && mvn test

.PHONY: format
format: ## Auto-format code (google-java-format via Spotless)
	cd customer-onboarding && mvn spotless:apply

.PHONY: check
check: ## Check formatting without modifying files
	cd customer-onboarding && mvn spotless:check

.PHONY: security
security: ## Run OWASP dependency-check (CVSS >= 7 fails)
	cd customer-onboarding && mvn verify -Psecurity-check

# ---------------------------------------------------------------------------
# Run
# ---------------------------------------------------------------------------

.PHONY: run
run: ## Start the application with dev profile
	cd customer-onboarding && mvn spring-boot:run -Dspring-boot.run.profiles=dev

# ---------------------------------------------------------------------------
# Docker
# ---------------------------------------------------------------------------

.PHONY: up
up: ## Start PostgreSQL + LocalStack containers
	cd customer-onboarding && docker compose up -d

.PHONY: down
down: ## Stop containers
	cd customer-onboarding && docker compose down

.PHONY: clean-docker
clean-docker: ## Stop containers and remove data volumes
	cd customer-onboarding && docker compose down -v

.PHONY: image
image: ## Build the Docker image
	cd customer-onboarding && docker build -t customer-onboarding .

# ---------------------------------------------------------------------------
# Help
# ---------------------------------------------------------------------------

.PHONY: help
help: ## Show this help
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | sort | awk 'BEGIN {FS = ":.*?## "}; {printf "\033[36m%-15s\033[0m %s\n", $$1, $$2}'

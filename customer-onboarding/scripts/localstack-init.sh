#!/bin/bash
# ===========================================================================
# Localstack Initialization Script — Acmebank Customer Onboarding
# ===========================================================================
# Runs when Localstack becomes ready (via /etc/localstack/init/ready.d/).
# Creates AWS resources for local development.
# ===========================================================================

set -euo pipefail

REGION="af-south-1"
ENDPOINT="http://localhost:4566"

# Database credentials source from environment (set in docker-compose or .env)
DB_USER="${POSTGRES_USER:-postgres}"
DB_PASS="${POSTGRES_PASSWORD:-localdev}"
DB_HOST="${DB_HOST:-postgres}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${POSTGRES_DB:-onboarding}"

echo "=== Initialising Localstack (region: $REGION) ==="

# ---------------------------------------------------------------------------
# S3 Buckets
# ---------------------------------------------------------------------------
echo "Creating S3 buckets..."

awslocal s3 mb "s3://onboarding-documents-dev" --region "$REGION"
awslocal s3 mb "s3://onboarding-biometrics-dev" --region "$REGION"

# Enable versioning (compliance: document audit trail)
awslocal s3api put-bucket-versioning \
  --bucket "onboarding-documents-dev" \
  --versioning-configuration Status=Enabled \
  --region "$REGION"

awslocal s3api put-bucket-versioning \
  --bucket "onboarding-biometrics-dev" \
  --versioning-configuration Status=Enabled \
  --region "$REGION"

echo "  ✓ S3 buckets created with versioning"

# ---------------------------------------------------------------------------
# SNS Topics
# ---------------------------------------------------------------------------
echo "Creating SNS topics..."

awslocal sns create-topic --name "onboarding-events-dev" --region "$REGION"
awslocal sns create-topic --name "onboarding-notifications-dev" --region "$REGION"

echo "  ✓ SNS topics created"

# ---------------------------------------------------------------------------
# SQS Queues
# ---------------------------------------------------------------------------
echo "Creating SQS queues..."

awslocal sqs create-queue --queue-name "onboarding-verification-dev" --region "$REGION"
awslocal sqs create-queue --queue-name "onboarding-notifications-dev" --region "$REGION"

# Dead-letter queues
awslocal sqs create-queue --queue-name "onboarding-verification-dlq-dev" --region "$REGION"
awslocal sqs create-queue --queue-name "onboarding-notifications-dlq-dev" --region "$REGION"

echo "  ✓ SQS queues created (with DLQs)"

# ---------------------------------------------------------------------------
# Secrets Manager
# ---------------------------------------------------------------------------
echo "Creating secrets..."

awslocal secretsmanager create-secret \
  --name "dev/onboarding/database" \
  --secret-string "{\"username\":\"${DB_USER}\",\"password\":\"${DB_PASS}\",\"host\":\"${DB_HOST}\",\"port\":\"${DB_PORT}\",\"dbname\":\"${DB_NAME}\"}" \
  --region "$REGION"

awslocal secretsmanager create-secret \
  --name "dev/onboarding/jwt-signing-key" \
  --secret-string "{\"key\":\"$(openssl rand -base64 32 2>/dev/null || head -c 32 /dev/urandom | base64)\"}" \
  --region "$REGION"

echo "  ✓ Secrets created"

# ---------------------------------------------------------------------------
# KMS Keys
# ---------------------------------------------------------------------------
echo "Creating KMS keys..."

awslocal kms create-key \
  --description "Onboarding data encryption key (dev)" \
  --region "$REGION"

echo "  ✓ KMS keys created"

echo "=== Localstack initialisation complete ==="

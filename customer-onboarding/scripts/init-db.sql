-- ===========================================================================
-- PostgreSQL Initialization Script — Acmebank Customer Onboarding
-- ===========================================================================
-- Runs automatically on first container startup via docker-entrypoint-initdb.d
-- The 'onboarding' database is created by POSTGRES_DB env var.
-- This script adds extensions and configures the database for development.
-- ===========================================================================

-- Enable UUID generation functions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Enable cryptographic functions (password hashing, encryption)
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Confirm extensions installed
DO $$
BEGIN
    RAISE NOTICE 'PostgreSQL extensions installed: uuid-ossp, pgcrypto';
END
$$;

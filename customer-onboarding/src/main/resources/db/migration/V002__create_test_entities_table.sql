-- =============================================================================
-- V002: Create test_entities table (INFRASTRUCTURE TESTING ONLY)
-- =============================================================================
-- WARNING: Delete this migration when creating actual domain schema.
-- This table validates: BaseEntity fields, optimistic locking, soft deletes,
-- JPA auditing, and repository operations.
-- =============================================================================

CREATE TABLE IF NOT EXISTS test_entities (
    -- Primary key (UUID for better distribution, no sequence contention)
    id              UUID            NOT NULL DEFAULT gen_random_uuid(),

    -- Optimistic locking version
    version         BIGINT          NOT NULL DEFAULT 0,

    -- Business fields (minimal — just for testing)
    name            VARCHAR(255)    NOT NULL,

    -- Audit fields (populated by Spring Data JPA Auditing)
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(255)    NOT NULL DEFAULT 'system',
    updated_by      VARCHAR(255)    NOT NULL DEFAULT 'system',

    -- Soft delete fields
    deleted_at      TIMESTAMPTZ,
    deleted_by      VARCHAR(255),

    -- Constraints
    CONSTRAINT pk_test_entities PRIMARY KEY (id)
);

-- Index: lookup by name (for query testing)
CREATE INDEX IF NOT EXISTS idx_test_entities_name
    ON test_entities (name);

-- Index: audit trail queries (find entities created in a time range)
CREATE INDEX IF NOT EXISTS idx_test_entities_created_at
    ON test_entities (created_at);

-- Index: soft delete filter (partial index for non-deleted records)
CREATE INDEX IF NOT EXISTS idx_test_entities_active
    ON test_entities (id)
    WHERE deleted_at IS NULL;

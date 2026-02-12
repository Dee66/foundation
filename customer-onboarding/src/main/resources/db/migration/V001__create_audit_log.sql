-- =============================================================================
-- V001: Create audit_log table (COMPLIANCE INFRASTRUCTURE)
-- =============================================================================
-- Captures all data change events for regulatory compliance (FICA/POPIA).
-- This table persists REGARDLESS of domain model - it is universal infrastructure.
-- =============================================================================

CREATE TABLE IF NOT EXISTS audit_log (
    -- Primary key
    id              UUID            NOT NULL DEFAULT gen_random_uuid(),

    -- What was changed
    table_name      VARCHAR(255)    NOT NULL,
    record_id       VARCHAR(255)    NOT NULL,
    action          VARCHAR(20)     NOT NULL,   -- INSERT, UPDATE, DELETE, SOFT_DELETE

    -- Change details (JSON diff: before/after)
    changes         JSONB,

    -- Who made the change
    user_id         VARCHAR(255)    NOT NULL,
    ip_address      VARCHAR(45),                -- IPv4 or IPv6

    -- When the change occurred
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),

    -- Constraints
    CONSTRAINT pk_audit_log PRIMARY KEY (id),
    CONSTRAINT chk_audit_log_action CHECK (action IN ('INSERT', 'UPDATE', 'DELETE', 'SOFT_DELETE'))
);

-- Index: lookup by table and record (find all changes for a specific entity)
CREATE INDEX IF NOT EXISTS idx_audit_log_table_record
    ON audit_log (table_name, record_id);

-- Index: lookup by user (find all changes by a specific user)
CREATE INDEX IF NOT EXISTS idx_audit_log_user_id
    ON audit_log (user_id);

-- Index: time-range queries (compliance reporting)
CREATE INDEX IF NOT EXISTS idx_audit_log_created_at
    ON audit_log (created_at);

-- Index: action type filter (e.g., find all deletes for compliance review)
CREATE INDEX IF NOT EXISTS idx_audit_log_action
    ON audit_log (action);

-- Comment on table purpose
COMMENT ON TABLE audit_log IS 'Compliance audit trail - captures all data change events for FICA/POPIA';
COMMENT ON COLUMN audit_log.changes IS 'JSON diff of changed fields: {"field": {"before": "old", "after": "new"}}';
COMMENT ON COLUMN audit_log.action IS 'Change type: INSERT, UPDATE, DELETE, or SOFT_DELETE';

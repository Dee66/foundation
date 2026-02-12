-- =============================================================================
-- V004: Create outbox_events table for Transactional Outbox pattern
-- =============================================================================
-- Part of reliable event publishing infrastructure.
-- Events are inserted in the same transaction as aggregate state changes.
-- A scheduled poller publishes pending events to SNS/SQS, then marks PUBLISHED.
-- Cleanup job deletes old PUBLISHED events.
-- =============================================================================

CREATE TABLE IF NOT EXISTS outbox_events (
    id              UUID PRIMARY KEY,
    event_type      VARCHAR(500)  NOT NULL,
    aggregate_id    UUID          NOT NULL,
    aggregate_type  VARCHAR(255)  NOT NULL,
    payload         TEXT          NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at    TIMESTAMP,
    retry_count     INT           NOT NULL DEFAULT 0,

    CONSTRAINT chk_outbox_status CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED'))
);

-- Index for the poller query: find PENDING events ordered by creation time
CREATE INDEX IF NOT EXISTS idx_outbox_status_created
    ON outbox_events (status, created_at);

-- Index for the cleanup query: find PUBLISHED events by published_at
CREATE INDEX IF NOT EXISTS idx_outbox_published_at
    ON outbox_events (status, published_at)
    WHERE status = 'PUBLISHED';

-- Index for aggregate-based queries (debugging, monitoring)
CREATE INDEX IF NOT EXISTS idx_outbox_aggregate
    ON outbox_events (aggregate_type, aggregate_id);

COMMENT ON TABLE outbox_events IS 'Transactional outbox for reliable domain event publishing';

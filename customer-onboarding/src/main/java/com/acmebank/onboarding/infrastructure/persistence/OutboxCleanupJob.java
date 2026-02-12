package com.acmebank.onboarding.infrastructure.persistence;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.acmebank.onboarding.infrastructure.persistence.OutboxEvent.OutboxStatus;

/**
 * Scheduled job that cleans up old published outbox events.
 *
 * <p>Runs daily to delete PUBLISHED events older than the configured retention
 * period (default: 7 days). This prevents unbounded growth of the outbox table
 * while keeping recent events for debugging/audit.</p>
 *
 * @see OutboxEvent
 * @see OutboxEventRepository
 */
@Component
public class OutboxCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxCleanupJob.class);

    /** Default retention period for published events. */
    static final Duration DEFAULT_RETENTION = Duration.ofDays(7);

    private final OutboxEventRepository repository;
    private final Duration retention;

    /**
     * Constructs the cleanup job with default retention.
     *
     * @param repository outbox event repository
     */
    @Autowired
    public OutboxCleanupJob(OutboxEventRepository repository) {
        this(repository, DEFAULT_RETENTION);
    }

    /**
     * Constructs the cleanup job with custom retention.
     *
     * @param repository outbox event repository
     * @param retention  how long to keep published events
     */
    OutboxCleanupJob(OutboxEventRepository repository, Duration retention) {
        if (repository == null) {
            throw new IllegalArgumentException("OutboxEventRepository must not be null");
        }
        if (retention == null || retention.isNegative() || retention.isZero()) {
            throw new IllegalArgumentException("Retention duration must be positive");
        }
        this.repository = repository;
        this.retention = retention;
    }

    /**
     * Deletes published outbox events older than retention period.
     * Runs once per day at 3:00 AM.
     */
    @Scheduled(cron = "${outbox.cleanup-cron:0 0 3 * * *}")
    @Transactional
    public void cleanupPublishedEvents() {
        Instant cutoff = Instant.now().minus(retention);

        log.info("Starting outbox cleanup: deleting PUBLISHED events older than {} (retention={})",
                cutoff, retention);

        int deleted = repository.deleteByStatusAndPublishedAtBefore(OutboxStatus.PUBLISHED, cutoff);

        log.info("Outbox cleanup complete: deleted {} published events", deleted);
    }

    /**
     * Returns the configured retention duration.
     */
    public Duration getRetention() {
        return retention;
    }
}

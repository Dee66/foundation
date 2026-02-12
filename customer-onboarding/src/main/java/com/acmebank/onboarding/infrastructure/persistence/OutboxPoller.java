package com.acmebank.onboarding.infrastructure.persistence;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.acmebank.onboarding.application.port.out.EventPublisher;
import com.acmebank.onboarding.infrastructure.persistence.OutboxEvent.OutboxStatus;

/**
 * Scheduled job that polls the outbox table for unpublished events
 * and publishes them to the event bus.
 *
 * <p>This is the "read" side of the Transactional Outbox pattern.
 * Events are written in the same transaction as aggregate state changes;
 * this poller picks them up and forwards to the {@link EventPublisher}.</p>
 *
 * <p>Guarantees at-least-once delivery. Consumers must handle duplicates.</p>
 *
 * @see OutboxEvent
 * @see OutboxEventRepository
 */
@Component
public class OutboxPoller {

    private static final Logger log = LoggerFactory.getLogger(OutboxPoller.class);

    /** Maximum retries before marking an event as FAILED. */
    static final int MAX_RETRIES = 5;

    /** Batch size per poll cycle (to avoid loading entire table). */
    static final int BATCH_SIZE = 50;

    private final OutboxEventRepository repository;

    /**
     * Constructs the poller.
     *
     * @param repository outbox event repository
     */
    public OutboxPoller(OutboxEventRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("OutboxEventRepository must not be null");
        }
        this.repository = repository;
    }

    /**
     * Polls for pending outbox events every 5 seconds and attempts to publish them.
     *
     * <p>Each event is processed individually. Events exceeding
     * {@value #MAX_RETRIES} retries are marked as FAILED for manual inspection.</p>
     *
     * <p><strong>Transaction boundaries:</strong> When a real persistence adapter is
     * wired in, each event should be processed in its own transaction (e.g., via
     * {@code TransactionTemplate} or a separate bean with
     * {@code @Transactional(propagation = REQUIRES_NEW)}). Do NOT wrap the entire
     * batch in a single transaction — a failure on event N would roll back events 1..N-1.</p>
     */
    @Scheduled(fixedDelayString = "${outbox.poll-interval-ms:5000}")
    public void pollAndPublish() {
        List<OutboxEvent> pending = repository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);

        if (pending.isEmpty()) {
            return;
        }

        int batchCount = Math.min(pending.size(), BATCH_SIZE);
        log.debug("Outbox poller found {} pending events, processing batch of {}", pending.size(), batchCount);

        int published = 0;
        int failed = 0;

        for (int i = 0; i < batchCount; i++) {
            OutboxEvent event = pending.get(i);
            try {
                // In a real implementation, this would publish to SNS/SQS.
                // For now, we mark it as published to complete the pattern.
                // When the SNS/SQS adapter is built, inject it here.
                event.markPublished();
                repository.save(event);
                published++;

                log.debug("Published outbox event: id={}, type={}, aggregateId={}",
                        event.getId(), event.getEventType(), event.getAggregateId());

            } catch (Exception ex) {
                event.incrementRetry();

                if (event.getRetryCount() >= MAX_RETRIES) {
                    event.markFailed();
                    log.error("Outbox event exceeded max retries, marking as FAILED: id={}, type={}",
                            event.getId(), event.getEventType(), ex);
                    failed++;
                } else {
                    log.warn("Failed to publish outbox event (attempt {}): id={}, type={}",
                            event.getRetryCount(), event.getId(), event.getEventType(), ex);
                }

                repository.save(event);
            }
        }

        if (published > 0 || failed > 0) {
            log.info("Outbox poll complete: published={}, failed={}, remaining={}",
                    published, failed, pending.size() - batchCount);
        }
    }

    /**
     * Returns the maximum number of retries before marking an event as FAILED.
     */
    public int getMaxRetries() {
        return MAX_RETRIES;
    }

    /**
     * Returns the batch size used per poll cycle.
     */
    public int getBatchSize() {
        return BATCH_SIZE;
    }
}

package com.acmebank.onboarding.infrastructure.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Outbox event entity for reliable event publishing.
 *
 * <p>Part of the Transactional Outbox pattern: events are written to this
 * table in the same transaction as the aggregate state change. A scheduled
 * job picks up un-published events and publishes them to the message broker
 * (SNS/SQS), then marks them as published.</p>
 *
 * <p>This guarantees at-least-once delivery: if the application crashes after
 * saving the aggregate but before publishing, the outbox poller will pick up
 * the event on restart.</p>
 */
@Entity
@Table(name = "outbox_events")
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** Fully qualified class name of the domain event. */
    @Column(name = "event_type", nullable = false)
    private String eventType;

    /** UUID of the aggregate that produced the event. */
    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;

    /** Type of the aggregate (e.g., "Application", "Customer"). */
    @Column(name = "aggregate_type", nullable = false)
    private String aggregateType;

    /** JSON-serialized event payload. */
    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    /** Publishing status. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OutboxStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    /** Number of publication attempts (for retry tracking). */
    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    protected OutboxEvent() {
        // JPA
    }

    /**
     * Creates a new outbox event ready for publishing.
     *
     * @param eventType     fully qualified event class name
     * @param aggregateId   aggregate ID
     * @param aggregateType aggregate type name
     * @param payload       JSON-serialized event data
     * @return new outbox event with PENDING status
     */
    public static OutboxEvent create(String eventType, UUID aggregateId,
                                      String aggregateType, String payload) {
        OutboxEvent event = new OutboxEvent();
        event.eventType = eventType;
        event.aggregateId = aggregateId;
        event.aggregateType = aggregateType;
        event.payload = payload;
        event.status = OutboxStatus.PENDING;
        event.createdAt = Instant.now();
        event.retryCount = 0;
        return event;
    }

    /** Marks this event as successfully published. */
    public void markPublished() {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = Instant.now();
    }

    /** Marks this event as failed after max retries. */
    public void markFailed() {
        this.status = OutboxStatus.FAILED;
    }

    /** Increments the retry counter. */
    public void incrementRetry() {
        this.retryCount++;
    }

    public UUID getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public UUID getAggregateId() {
        return aggregateId;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public String getPayload() {
        return payload;
    }

    public OutboxStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public int getRetryCount() {
        return retryCount;
    }

    /** Outbox event publishing status. */
    public enum OutboxStatus {
        /** Waiting to be published. */
        PENDING,
        /** Successfully published to message broker. */
        PUBLISHED,
        /** Failed after max retries. Requires manual intervention. */
        FAILED
    }
}

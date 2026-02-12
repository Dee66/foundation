package com.acmebank.onboarding.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Marker interface for domain events raised by aggregate roots.
 *
 * <p>Domain events capture something important that happened in the domain.
 * They are immutable facts produced by aggregates and consumed by event
 * handlers (within or across bounded contexts).</p>
 *
 * <p>Implementations should be records for immutability and conciseness:</p>
 * <pre>{@code
 * public record CustomerCreated(
 *     UUID eventId,
 *     Instant occurredAt,
 *     UUID aggregateId,
 *     String idNumber
 * ) implements DomainEvent {}
 * }</pre>
 *
 * @see AggregateRoot#registerEvent(DomainEvent)
 */
public interface DomainEvent {

    /** Unique identifier for this event instance. */
    UUID eventId();

    /** Timestamp when the event occurred. */
    Instant occurredAt();

    /** Identifier of the aggregate that produced this event. */
    UUID aggregateId();
}

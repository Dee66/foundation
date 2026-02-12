package com.acmebank.onboarding.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;

/**
 * Base class for DDD Aggregate Roots that extends {@link BaseEntity} with
 * domain event registration.
 *
 * <p>Aggregate roots collect domain events during a business operation. These
 * events are published after the aggregate is persisted, ensuring atomicity
 * between state change and event publication (typically via Spring's
 * {@code @TransactionalEventListener} or an outbox pattern).</p>
 *
 * <h3>Usage pattern:</h3>
 * <pre>{@code
 * @Aggregate(boundedContext = "onboarding")
 * @Entity
 * public class Application extends AggregateRoot {
 *     public void submit() {
 *         // validate invariants...
 *         registerEvent(new ApplicationSubmitted(
 *             UUID.randomUUID(), Instant.now(), getId()));
 *     }
 * }
 * }</pre>
 *
 * <p>The application service (or repository adapter) calls {@link #domainEvents()}
 * after save and publishes them, then calls {@link #clearDomainEvents()}.</p>
 *
 * @see Aggregate
 * @see DomainEvent
 */
@MappedSuperclass
public abstract class AggregateRoot extends BaseEntity {

    @Transient
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    protected AggregateRoot() {
        super();
    }

    /**
     * Register a domain event to be published after the aggregate is persisted.
     *
     * @param event the domain event; must not be null
     * @throws IllegalArgumentException if event is null
     */
    protected void registerEvent(DomainEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Domain event must not be null");
        }
        domainEvents.add(event);
    }

    /**
     * Returns an unmodifiable view of the currently registered domain events.
     *
     * @return list of pending domain events (never null)
     */
    public List<DomainEvent> domainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    /**
     * Clears all registered domain events. Called after events have been
     * published to prevent duplicate publication.
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }
}

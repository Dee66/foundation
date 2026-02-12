package com.acmebank.onboarding.application.port.out;

import com.acmebank.onboarding.domain.model.DomainEvent;

import java.util.List;

/**
 * Outbound port for publishing domain events.
 *
 * <p>Decouples aggregate roots from the event publishing mechanism.
 * Implementations may use Spring's {@code ApplicationEventPublisher},
 * an outbox table, SNS/SQS, or any message broker.</p>
 *
 * <p>The application service calls this after persisting an aggregate:</p>
 * <pre>{@code
 * repository.save(aggregate);
 * eventPublisher.publishAll(aggregate.domainEvents());
 * aggregate.clearDomainEvents();
 * }</pre>
 *
 * @see DomainEvent
 */
public interface EventPublisher {

    /**
     * Publishes a single domain event.
     *
     * @param event the event to publish; must not be null
     */
    void publish(DomainEvent event);

    /**
     * Publishes multiple domain events in order.
     *
     * @param events the events to publish; must not be null or contain nulls
     */
    default void publishAll(List<DomainEvent> events) {
        if (events == null) {
            throw new IllegalArgumentException("Events list must not be null");
        }
        events.forEach(this::publish);
    }
}

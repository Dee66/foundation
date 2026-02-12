package com.acmebank.onboarding.application.port.in;

import com.acmebank.onboarding.domain.model.DomainEvent;

/**
 * Inbound port for handling domain events.
 *
 * <p>Implementations process specific types of domain events. The event
 * consumer framework routes incoming events to the appropriate handler
 * based on the event type.</p>
 *
 * <p>Handlers must be idempotent: the same event may be delivered more
 * than once (at-least-once delivery guarantee from SQS).</p>
 *
 * @see DomainEvent
 */
public interface EventHandler {

    /**
     * Handles a domain event.
     *
     * @param event the domain event to process
     */
    void handle(DomainEvent event);

    /**
     * Returns the event type this handler can process.
     *
     * <p>Used by the event router to dispatch events to the correct handler.
     * The event type should match the fully qualified class name of the event
     * (or a logical name if using a type registry).</p>
     *
     * @return the event type string this handler supports
     */
    String supportedEventType();

    /**
     * Returns whether this handler can process the given event type.
     *
     * <p>Default implementation compares against {@link #supportedEventType()}.
     * Override for handlers that support multiple event types.</p>
     *
     * @param eventType the event type to check
     * @return true if this handler can process the event type
     */
    default boolean canHandle(String eventType) {
        return supportedEventType() != null && supportedEventType().equals(eventType);
    }
}

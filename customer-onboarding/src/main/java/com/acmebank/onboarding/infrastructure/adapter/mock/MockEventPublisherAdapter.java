package com.acmebank.onboarding.infrastructure.adapter.mock;

import com.acmebank.onboarding.application.port.out.EventPublisher;
import com.acmebank.onboarding.domain.model.DomainEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * In-memory event publisher for development and testing.
 *
 * <p>Stores published events in a list for assertion. Thread-safe via
 * synchronized list.</p>
 */
@Component
@Profile("dev")
public class MockEventPublisherAdapter implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MockEventPublisherAdapter.class);
    private final List<DomainEvent> publishedEvents = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void publish(DomainEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event must not be null");
        }
        log.info("Publishing domain event: type={}, eventId={}, aggregateId={}",
                event.getClass().getSimpleName(), event.eventId(), event.aggregateId());
        publishedEvents.add(event);
    }

    /**
     * Returns all published events for test assertions.
     *
     * @return unmodifiable list of published events
     */
    public List<DomainEvent> getPublishedEvents() {
        return Collections.unmodifiableList(publishedEvents);
    }

    /**
     * Returns published events filtered by type.
     *
     * @param eventType the class of events to filter
     * @param <T>       event type
     * @return list of matching events
     */
    public <T extends DomainEvent> List<T> getPublishedEventsOfType(Class<T> eventType) {
        return publishedEvents.stream()
                .filter(eventType::isInstance)
                .map(eventType::cast)
                .toList();
    }

    /** Clears all stored events. Call in test setup. */
    public void clear() {
        publishedEvents.clear();
    }
}

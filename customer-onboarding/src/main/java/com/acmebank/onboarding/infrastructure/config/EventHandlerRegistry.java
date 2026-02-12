package com.acmebank.onboarding.infrastructure.config;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.acmebank.onboarding.application.port.in.EventHandler;
import com.acmebank.onboarding.domain.model.DomainEvent;

/**
 * Registry that maps event types to their handlers and routes events accordingly.
 *
 * <p>All {@link EventHandler} beans are auto-discovered via constructor injection.
 * When an event arrives, the registry finds the appropriate handler by event type
 * and delegates processing. If no handler is found, the event is logged and skipped.</p>
 *
 * <p>Duplicate handler registrations for the same event type are detected at startup
 * and logged as warnings.</p>
 *
 * @see EventHandler
 */
@Component
public class EventHandlerRegistry {

    private static final Logger log = LoggerFactory.getLogger(EventHandlerRegistry.class);

    private final Map<String, EventHandler> handlers;

    /**
     * Constructs the registry with all discovered event handlers.
     *
     * @param eventHandlers list of event handler beans (may be empty)
     */
    public EventHandlerRegistry(List<EventHandler> eventHandlers) {
        this.handlers = new ConcurrentHashMap<>();

        if (eventHandlers != null) {
            for (EventHandler handler : eventHandlers) {
                String eventType = handler.supportedEventType();
                if (eventType == null || eventType.isBlank()) {
                    log.warn("EventHandler {} has null/blank supportedEventType, skipping registration",
                            handler.getClass().getSimpleName());
                    continue;
                }

                EventHandler existing = handlers.putIfAbsent(eventType, handler);
                if (existing != null) {
                    log.warn("Duplicate EventHandler for type '{}': {} vs {} — keeping first",
                            eventType, existing.getClass().getSimpleName(),
                            handler.getClass().getSimpleName());
                } else {
                    log.info("Registered EventHandler: {} → {}",
                            eventType, handler.getClass().getSimpleName());
                }
            }
        }

        log.info("EventHandlerRegistry initialized with {} handler(s)", handlers.size());
    }

    /**
     * Routes a domain event to its handler.
     *
     * @param eventType the event type string
     * @param event     the domain event to process
     * @return true if a handler was found and invoked, false otherwise
     */
    public boolean route(String eventType, DomainEvent event) {
        if (eventType == null || eventType.isBlank()) {
            log.warn("Cannot route event with null/blank type");
            return false;
        }

        // Fast path: direct HashMap lookup by supportedEventType()
        EventHandler handler = handlers.get(eventType);

        // Slow path: check canHandle() for multi-type handlers
        if (handler == null) {
            handler = handlers.values().stream()
                    .filter(h -> h.canHandle(eventType))
                    .findFirst()
                    .orElse(null);
        }

        if (handler == null) {
            log.debug("No handler registered for event type: {}", eventType);
            return false;
        }

        log.debug("Routing event type '{}' to handler {}", eventType, handler.getClass().getSimpleName());
        handler.handle(event);
        return true;
    }

    /**
     * Finds the handler for a given event type.
     *
     * @param eventType the event type to look up
     * @return the handler, or empty if none registered
     */
    public Optional<EventHandler> findHandler(String eventType) {
        EventHandler handler = handlers.get(eventType);
        if (handler == null) {
            handler = handlers.values().stream()
                    .filter(h -> h.canHandle(eventType))
                    .findFirst()
                    .orElse(null);
        }
        return Optional.ofNullable(handler);
    }

    /**
     * Returns the number of registered handlers.
     *
     * @return handler count
     */
    public int handlerCount() {
        return handlers.size();
    }
}

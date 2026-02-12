package com.acmebank.onboarding.application.port.in;

import com.acmebank.onboarding.domain.model.DomainEvent;

/**
 * Processes a specific type of domain event routed by the event consumer framework.
 *
 * <p>Handlers must be idempotent — SQS provides at-least-once delivery, so the same event may
 * arrive more than once.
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
   * <p>Used by the event router to dispatch events to the correct handler. The event type should
   * match the fully qualified class name of the event (or a logical name if using a type registry).
   *
   * @return the event type string this handler supports
   */
  String supportedEventType();

  /**
   * Returns whether this handler can process the given event type.
   *
   * <p>Default implementation compares against {@link #supportedEventType()}. Override for handlers
   * that support multiple event types.
   *
   * @param eventType the event type to check
   * @return true if this handler can process the event type
   */
  default boolean canHandle(String eventType) {
    return supportedEventType() != null && supportedEventType().equals(eventType);
  }
}

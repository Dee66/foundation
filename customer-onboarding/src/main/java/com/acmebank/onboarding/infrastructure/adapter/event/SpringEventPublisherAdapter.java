package com.acmebank.onboarding.infrastructure.adapter.event;

import com.acmebank.onboarding.application.port.out.EventPublisher;
import com.acmebank.onboarding.domain.model.DomainEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Publishes domain events via Spring's {@link ApplicationEventPublisher}.
 *
 * <p>Listeners annotated with {@code @TransactionalEventListener} can react
 * to these events after the transaction commits — ideal for sending
 * notifications, updating read models, or publishing to SNS/SQS.</p>
 *
 * <p>Active outside the "dev" profile where {@code MockEventPublisherAdapter}
 * takes precedence.</p>
 */
@Component
@Profile("!dev")
public class SpringEventPublisherAdapter implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(SpringEventPublisherAdapter.class);
    private final ApplicationEventPublisher applicationEventPublisher;

    public SpringEventPublisherAdapter(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Override
    public void publish(DomainEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event must not be null");
        }
        log.debug("Publishing domain event via Spring: type={}, eventId={}, aggregateId={}",
                event.getClass().getSimpleName(), event.eventId(), event.aggregateId());
        applicationEventPublisher.publishEvent(event);
    }
}

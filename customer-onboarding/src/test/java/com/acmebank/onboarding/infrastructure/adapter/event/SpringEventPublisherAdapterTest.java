package com.acmebank.onboarding.infrastructure.adapter.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.UUID;

import com.acmebank.onboarding.domain.model.DomainEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

@DisplayName("SpringEventPublisherAdapter")
class SpringEventPublisherAdapterTest {

    private ApplicationEventPublisher mockPublisher;
    private SpringEventPublisherAdapter adapter;

    record TestEvent(UUID eventId, Instant occurredAt, UUID aggregateId) implements DomainEvent {}

    @BeforeEach
    void setUp() {
        mockPublisher = mock(ApplicationEventPublisher.class);
        adapter = new SpringEventPublisherAdapter(mockPublisher);
    }

    @Nested
    @DisplayName("publish()")
    class PublishTests {

        @Test
        @DisplayName("delegates to Spring ApplicationEventPublisher")
        void publish_validEvent_delegatesToSpring() {
            var event = new TestEvent(UUID.randomUUID(), Instant.now(), UUID.randomUUID());

            adapter.publish(event);

            verify(mockPublisher).publishEvent(event);
        }

        @Test
        @DisplayName("rejects null event")
        void publish_nullEvent_throws() {
            assertThatThrownBy(() -> adapter.publish(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must not be null");
        }
    }
}

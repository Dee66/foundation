package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.acmebank.onboarding.domain.model.DomainEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("MockEventPublisherAdapter")
class MockEventPublisherAdapterTest {

    private MockEventPublisherAdapter adapter;

    record TestEventA(UUID eventId, Instant occurredAt, UUID aggregateId) implements DomainEvent {}
    record TestEventB(UUID eventId, Instant occurredAt, UUID aggregateId) implements DomainEvent {}

    @BeforeEach
    void setUp() {
        adapter = new MockEventPublisherAdapter();
    }

    @Nested
    @DisplayName("publish()")
    class PublishTests {

        @Test
        @DisplayName("stores published event")
        void publish_validEvent_storedInList() {
            var event = new TestEventA(UUID.randomUUID(), Instant.now(), UUID.randomUUID());

            adapter.publish(event);

            assertThat(adapter.getPublishedEvents()).hasSize(1);
            assertThat(adapter.getPublishedEvents().get(0)).isEqualTo(event);
        }

        @Test
        @DisplayName("rejects null event")
        void publish_nullEvent_throws() {
            assertThatThrownBy(() -> adapter.publish(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must not be null");
        }
    }

    @Nested
    @DisplayName("publishAll()")
    class PublishAllTests {

        @Test
        @DisplayName("publishes multiple events in order")
        void publishAll_multipleEvents_allStored() {
            var event1 = new TestEventA(UUID.randomUUID(), Instant.now(), UUID.randomUUID());
            var event2 = new TestEventB(UUID.randomUUID(), Instant.now(), UUID.randomUUID());

            adapter.publishAll(List.of(event1, event2));

            assertThat(adapter.getPublishedEvents()).containsExactly(event1, event2);
        }

        @Test
        @DisplayName("rejects null list")
        void publishAll_nullList_throws() {
            assertThatThrownBy(() -> adapter.publishAll(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("getPublishedEventsOfType()")
    class FilterByTypeTests {

        @Test
        @DisplayName("filters events by type")
        void getPublishedEventsOfType_mixedEvents_filtersCorrectly() {
            var eventA = new TestEventA(UUID.randomUUID(), Instant.now(), UUID.randomUUID());
            var eventB = new TestEventB(UUID.randomUUID(), Instant.now(), UUID.randomUUID());
            var eventA2 = new TestEventA(UUID.randomUUID(), Instant.now(), UUID.randomUUID());

            adapter.publish(eventA);
            adapter.publish(eventB);
            adapter.publish(eventA2);

            List<TestEventA> typeAEvents = adapter.getPublishedEventsOfType(TestEventA.class);

            assertThat(typeAEvents).hasSize(2).containsExactly(eventA, eventA2);
        }

        @Test
        @DisplayName("returns empty list when no events of type")
        void getPublishedEventsOfType_noMatch_emptyList() {
            var event = new TestEventA(UUID.randomUUID(), Instant.now(), UUID.randomUUID());
            adapter.publish(event);

            assertThat(adapter.getPublishedEventsOfType(TestEventB.class)).isEmpty();
        }
    }

    @Nested
    @DisplayName("clear()")
    class ClearTests {

        @Test
        @DisplayName("removes all stored events")
        void clear_afterPublish_emptyList() {
            adapter.publish(new TestEventA(UUID.randomUUID(), Instant.now(), UUID.randomUUID()));
            adapter.publish(new TestEventB(UUID.randomUUID(), Instant.now(), UUID.randomUUID()));

            adapter.clear();

            assertThat(adapter.getPublishedEvents()).isEmpty();
        }
    }
}

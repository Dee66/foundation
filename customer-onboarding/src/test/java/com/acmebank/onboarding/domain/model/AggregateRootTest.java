package com.acmebank.onboarding.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("AggregateRoot")
class AggregateRootTest {

    /**
     * Concrete test implementation of AggregateRoot.
     * Exposes registerEvent for testing purposes.
     */
    static class TestAggregate extends AggregateRoot {
        void doSomething() {
            registerEvent(new TestEvent(UUID.randomUUID(), Instant.now(), getId()));
        }

        void registerNull() {
            registerEvent(null);
        }
    }

    record TestEvent(UUID eventId, Instant occurredAt, UUID aggregateId) implements DomainEvent {}

    @Nested
    @DisplayName("domainEvents()")
    class DomainEventsTests {

        @Test
        @DisplayName("returns empty list when no events registered")
        void domainEvents_noEvents_emptyList() {
            var aggregate = new TestAggregate();
            assertThat(aggregate.domainEvents()).isEmpty();
        }

        @Test
        @DisplayName("returns registered events in order")
        void domainEvents_afterRegistration_containsEvents() {
            var aggregate = new TestAggregate();
            aggregate.doSomething();
            aggregate.doSomething();

            assertThat(aggregate.domainEvents()).hasSize(2);
            assertThat(aggregate.domainEvents().get(0)).isInstanceOf(TestEvent.class);
        }

        @Test
        @DisplayName("returns unmodifiable list")
        void domainEvents_returnedList_isUnmodifiable() {
            var aggregate = new TestAggregate();
            aggregate.doSomething();

            assertThatThrownBy(() -> aggregate.domainEvents().add(
                    new TestEvent(UUID.randomUUID(), Instant.now(), null)))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("registerEvent()")
    class RegisterEventTests {

        @Test
        @DisplayName("rejects null event")
        void registerEvent_null_throwsException() {
            var aggregate = new TestAggregate();

            assertThatThrownBy(aggregate::registerNull)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must not be null");
        }

        @Test
        @DisplayName("adds event to domain events list")
        void registerEvent_validEvent_addsToList() {
            var aggregate = new TestAggregate();
            aggregate.doSomething();

            assertThat(aggregate.domainEvents()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("clearDomainEvents()")
    class ClearDomainEventsTests {

        @Test
        @DisplayName("removes all registered events")
        void clearDomainEvents_afterRegistration_emptyList() {
            var aggregate = new TestAggregate();
            aggregate.doSomething();
            aggregate.doSomething();

            assertThat(aggregate.domainEvents()).hasSize(2);

            aggregate.clearDomainEvents();

            assertThat(aggregate.domainEvents()).isEmpty();
        }

        @Test
        @DisplayName("allows re-registration after clear")
        void clearDomainEvents_thenRegister_containsNewEvent() {
            var aggregate = new TestAggregate();
            aggregate.doSomething();
            aggregate.clearDomainEvents();
            aggregate.doSomething();

            assertThat(aggregate.domainEvents()).hasSize(1);
        }
    }
}

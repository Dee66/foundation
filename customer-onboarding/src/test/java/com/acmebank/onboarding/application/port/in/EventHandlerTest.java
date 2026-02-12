package com.acmebank.onboarding.application.port.in;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.acmebank.onboarding.domain.model.DomainEvent;

@DisplayName("EventHandler")
class EventHandlerTest {

    @Nested
    @DisplayName("canHandle")
    class CanHandleTests {

        @Test
        @DisplayName("returns true for matching event type")
        void canHandle_matchingType_returnsTrue() {
            EventHandler handler = testHandler("TestEvent");
            assertThat(handler.canHandle("TestEvent")).isTrue();
        }

        @Test
        @DisplayName("returns false for non-matching event type")
        void canHandle_nonMatchingType_returnsFalse() {
            EventHandler handler = testHandler("TestEvent");
            assertThat(handler.canHandle("OtherEvent")).isFalse();
        }

        @Test
        @DisplayName("returns false for null event type")
        void canHandle_nullType_returnsFalse() {
            EventHandler handler = testHandler("TestEvent");
            assertThat(handler.canHandle(null)).isFalse();
        }

        @Test
        @DisplayName("returns false when supportedEventType is null")
        void canHandle_nullSupportedType_returnsFalse() {
            EventHandler handler = testHandler(null);
            assertThat(handler.canHandle("TestEvent")).isFalse();
        }
    }

    @Nested
    @DisplayName("interface contract")
    class InterfaceContractTests {

        @Test
        @DisplayName("handle is callable with domain event")
        void handle_withDomainEvent_isCallable() {
            boolean[] called = {false};
            EventHandler handler = new EventHandler() {
                @Override
                public void handle(DomainEvent event) {
                    called[0] = true;
                }

                @Override
                public String supportedEventType() {
                    return "TestEvent";
                }
            };

            DomainEvent event = new DomainEvent() {
                @Override
                public UUID eventId() { return UUID.randomUUID(); }

                @Override
                public Instant occurredAt() { return Instant.now(); }

                @Override
                public UUID aggregateId() { return UUID.randomUUID(); }
            };

            handler.handle(event);
            assertThat(called[0]).isTrue();
        }
    }

    private static EventHandler testHandler(String eventType) {
        return new EventHandler() {
            @Override
            public void handle(DomainEvent event) { }

            @Override
            public String supportedEventType() {
                return eventType;
            }
        };
    }
}

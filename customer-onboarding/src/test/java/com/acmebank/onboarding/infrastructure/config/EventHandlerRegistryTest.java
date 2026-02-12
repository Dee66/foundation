package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.acmebank.onboarding.application.port.in.EventHandler;
import com.acmebank.onboarding.domain.model.DomainEvent;

@DisplayName("EventHandlerRegistry")
class EventHandlerRegistryTest {

    @Nested
    @DisplayName("constructor")
    class ConstructorTests {

        @Test
        @DisplayName("initializes with empty handler list")
        void constructor_emptyList_createsEmptyRegistry() {
            EventHandlerRegistry registry = new EventHandlerRegistry(Collections.emptyList());
            assertThat(registry.handlerCount()).isZero();
        }

        @Test
        @DisplayName("initializes with null handler list")
        void constructor_nullList_createsEmptyRegistry() {
            EventHandlerRegistry registry = new EventHandlerRegistry(null);
            assertThat(registry.handlerCount()).isZero();
        }

        @Test
        @DisplayName("registers handler with valid event type")
        void constructor_validHandler_isRegistered() {
            EventHandler handler = testHandler("TestEvent");
            EventHandlerRegistry registry = new EventHandlerRegistry(List.of(handler));

            assertThat(registry.handlerCount()).isEqualTo(1);
            assertThat(registry.findHandler("TestEvent")).isPresent();
        }

        @Test
        @DisplayName("skips handler with null event type")
        void constructor_nullEventType_isSkipped() {
            EventHandler handler = testHandler(null);
            EventHandlerRegistry registry = new EventHandlerRegistry(List.of(handler));

            assertThat(registry.handlerCount()).isZero();
        }

        @Test
        @DisplayName("skips handler with blank event type")
        void constructor_blankEventType_isSkipped() {
            EventHandler handler = testHandler("   ");
            EventHandlerRegistry registry = new EventHandlerRegistry(List.of(handler));

            assertThat(registry.handlerCount()).isZero();
        }

        @Test
        @DisplayName("registers multiple handlers")
        void constructor_multipleHandlers_allRegistered() {
            EventHandler h1 = testHandler("Event1");
            EventHandler h2 = testHandler("Event2");
            EventHandlerRegistry registry = new EventHandlerRegistry(List.of(h1, h2));

            assertThat(registry.handlerCount()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("route")
    class RouteTests {

        @Test
        @DisplayName("routes event to correct handler")
        void route_knownType_invokesHandler() {
            TestEventHandler handler = new TestEventHandler("TestEvent");
            EventHandlerRegistry registry = new EventHandlerRegistry(List.of(handler));

            DomainEvent event = testEvent();
            boolean result = registry.route("TestEvent", event);

            assertThat(result).isTrue();
            assertThat(handler.handled).isTrue();
        }

        @Test
        @DisplayName("returns false for unknown event type")
        void route_unknownType_returnsFalse() {
            EventHandlerRegistry registry = new EventHandlerRegistry(Collections.emptyList());

            boolean result = registry.route("UnknownEvent", testEvent());

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns false for null event type")
        void route_nullType_returnsFalse() {
            EventHandlerRegistry registry = new EventHandlerRegistry(Collections.emptyList());

            boolean result = registry.route(null, testEvent());

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns false for blank event type")
        void route_blankType_returnsFalse() {
            EventHandlerRegistry registry = new EventHandlerRegistry(Collections.emptyList());

            boolean result = registry.route("   ", testEvent());

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("routes via canHandle fallback for multi-type handler")
        void route_multiTypeHandler_usesCanHandleFallback() {
            // Handler registered under "PrimaryEvent" but also handles "SecondaryEvent"
            MultiTypeHandler handler = new MultiTypeHandler("PrimaryEvent", "SecondaryEvent");
            EventHandlerRegistry registry = new EventHandlerRegistry(List.of(handler));

            // Direct lookup works (canHandle not called, so lastHandledType stays null)
            assertThat(registry.route("PrimaryEvent", testEvent())).isTrue();

            // canHandle fallback works for secondary type
            assertThat(registry.route("SecondaryEvent", testEvent())).isTrue();
            assertThat(handler.lastHandledType).isEqualTo("SecondaryEvent");
        }
    }

    @Nested
    @DisplayName("findHandler")
    class FindHandlerTests {

        @Test
        @DisplayName("returns handler for registered type")
        void findHandler_registeredType_returnsHandler() {
            EventHandler handler = testHandler("TestEvent");
            EventHandlerRegistry registry = new EventHandlerRegistry(List.of(handler));

            assertThat(registry.findHandler("TestEvent")).isPresent();
            assertThat(registry.findHandler("TestEvent").get()).isSameAs(handler);
        }

        @Test
        @DisplayName("returns empty for unregistered type")
        void findHandler_unregisteredType_returnsEmpty() {
            EventHandlerRegistry registry = new EventHandlerRegistry(Collections.emptyList());

            assertThat(registry.findHandler("Unknown")).isEmpty();
        }

        @Test
        @DisplayName("finds handler via canHandle fallback for multi-type handler")
        void findHandler_multiTypeHandler_usesCanHandleFallback() {
            MultiTypeHandler handler = new MultiTypeHandler("PrimaryEvent", "SecondaryEvent");
            EventHandlerRegistry registry = new EventHandlerRegistry(List.of(handler));

            assertThat(registry.findHandler("SecondaryEvent")).isPresent();
            assertThat(registry.findHandler("SecondaryEvent").get()).isSameAs(handler);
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

    private static DomainEvent testEvent() {
        return new DomainEvent() {
            @Override
            public UUID eventId() { return UUID.randomUUID(); }

            @Override
            public Instant occurredAt() { return Instant.now(); }

            @Override
            public UUID aggregateId() { return UUID.randomUUID(); }
        };
    }

    /** Test handler that records invocations. */
    private static class TestEventHandler implements EventHandler {
        private final String eventType;
        boolean handled = false;

        TestEventHandler(String eventType) {
            this.eventType = eventType;
        }

        @Override
        public void handle(DomainEvent event) {
            this.handled = true;
        }

        @Override
        public String supportedEventType() {
            return eventType;
        }
    }

    /** Multi-type handler that supports multiple event types via canHandle. */
    private static class MultiTypeHandler implements EventHandler {
        private final String primaryType;
        private final Set<String> supportedTypes;
        String lastHandledType;

        MultiTypeHandler(String primaryType, String... additionalTypes) {
            this.primaryType = primaryType;
            var types = new java.util.HashSet<>(Set.of(additionalTypes));
            types.add(primaryType);
            this.supportedTypes = Set.copyOf(types);
        }

        @Override
        public void handle(DomainEvent event) {
            // Track which type triggered the handle (set by test via route call)
        }

        @Override
        public String supportedEventType() {
            return primaryType;
        }

        @Override
        public boolean canHandle(String eventType) {
            if (supportedTypes.contains(eventType)) {
                lastHandledType = eventType;
                return true;
            }
            return false;
        }
    }
}

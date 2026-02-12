package com.acmebank.onboarding.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("OutboxEvent")
class OutboxEventTest {

    @Nested
    @DisplayName("create()")
    class CreateTests {

        @Test
        @DisplayName("creates PENDING event with all fields set")
        void create_validArgs_pendingEvent() {
            UUID aggregateId = UUID.randomUUID();

            OutboxEvent event = OutboxEvent.create(
                    "com.acmebank.onboarding.domain.event.CustomerCreated",
                    aggregateId,
                    "Customer",
                    "{\"name\":\"test\"}"
            );

            assertThat(event.getEventType())
                    .isEqualTo("com.acmebank.onboarding.domain.event.CustomerCreated");
            assertThat(event.getAggregateId()).isEqualTo(aggregateId);
            assertThat(event.getAggregateType()).isEqualTo("Customer");
            assertThat(event.getPayload()).isEqualTo("{\"name\":\"test\"}");
            assertThat(event.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.PENDING);
            assertThat(event.getCreatedAt()).isNotNull();
            assertThat(event.getPublishedAt()).isNull();
            assertThat(event.getRetryCount()).isZero();
        }
    }

    @Nested
    @DisplayName("lifecycle")
    class LifecycleTests {

        @Test
        @DisplayName("markPublished sets status and publishedAt")
        void markPublished_setsStatusAndTimestamp() {
            OutboxEvent event = OutboxEvent.create("type", UUID.randomUUID(), "Agg", "{}");

            event.markPublished();

            assertThat(event.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.PUBLISHED);
            assertThat(event.getPublishedAt()).isNotNull();
        }

        @Test
        @DisplayName("markFailed sets status to FAILED")
        void markFailed_setsFailedStatus() {
            OutboxEvent event = OutboxEvent.create("type", UUID.randomUUID(), "Agg", "{}");

            event.markFailed();

            assertThat(event.getStatus()).isEqualTo(OutboxEvent.OutboxStatus.FAILED);
        }

        @Test
        @DisplayName("incrementRetry increases counter")
        void incrementRetry_incrementsCounter() {
            OutboxEvent event = OutboxEvent.create("type", UUID.randomUUID(), "Agg", "{}");

            event.incrementRetry();
            event.incrementRetry();
            event.incrementRetry();

            assertThat(event.getRetryCount()).isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("OutboxStatus")
    class OutboxStatusTests {

        @Test
        @DisplayName("has all expected values")
        void values_containsAllStatuses() {
            assertThat(OutboxEvent.OutboxStatus.values()).containsExactly(
                    OutboxEvent.OutboxStatus.PENDING,
                    OutboxEvent.OutboxStatus.PUBLISHED,
                    OutboxEvent.OutboxStatus.FAILED
            );
        }
    }
}

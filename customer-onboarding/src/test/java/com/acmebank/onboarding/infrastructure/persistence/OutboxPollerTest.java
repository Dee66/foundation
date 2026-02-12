package com.acmebank.onboarding.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.acmebank.onboarding.infrastructure.persistence.OutboxEvent.OutboxStatus;

@DisplayName("OutboxPoller")
class OutboxPollerTest {

    private OutboxEventRepository repository;
    private OutboxPoller poller;

    @BeforeEach
    void setUp() {
        repository = mock(OutboxEventRepository.class);
        poller = new OutboxPoller(repository);
    }

    @Test
    @DisplayName("constructor rejects null repository")
    void constructor_nullRepository_throwsIllegalArgument() {
        assertThatThrownBy(() -> new OutboxPoller(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be null");
    }

    @Nested
    @DisplayName("pollAndPublish")
    class PollAndPublishTests {

        @Test
        @DisplayName("does nothing when no pending events")
        void pollAndPublish_noPendingEvents_doesNothing() {
            when(repository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                    .thenReturn(Collections.emptyList());

            poller.pollAndPublish();

            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("publishes pending event and marks as PUBLISHED")
        void pollAndPublish_pendingEvent_marksPublished() {
            OutboxEvent event = OutboxEvent.create("TestEvent", UUID.randomUUID(), "TestAggregate", "{}");
            when(repository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                    .thenReturn(List.of(event));

            poller.pollAndPublish();

            assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
            assertThat(event.getPublishedAt()).isNotNull();
            verify(repository).save(event);
        }

        @Test
        @DisplayName("processes up to BATCH_SIZE events")
        void pollAndPublish_manyEvents_respectsBatchSize() {
            List<OutboxEvent> events = new java.util.ArrayList<>();
            for (int i = 0; i < OutboxPoller.BATCH_SIZE + 10; i++) {
                events.add(OutboxEvent.create("TestEvent", UUID.randomUUID(), "Agg", "{}"));
            }
            when(repository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                    .thenReturn(events);

            poller.pollAndPublish();

            // Only BATCH_SIZE events should be saved
            verify(repository, times(OutboxPoller.BATCH_SIZE)).save(any(OutboxEvent.class));
        }

        @Test
        @DisplayName("publishes multiple events in order")
        void pollAndPublish_multipleEvents_publishesAll() {
            OutboxEvent event1 = OutboxEvent.create("Event1", UUID.randomUUID(), "Agg", "{}");
            OutboxEvent event2 = OutboxEvent.create("Event2", UUID.randomUUID(), "Agg", "{}");
            when(repository.findByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                    .thenReturn(List.of(event1, event2));

            poller.pollAndPublish();

            assertThat(event1.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
            assertThat(event2.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
            verify(repository, times(2)).save(any(OutboxEvent.class));
        }
    }

    @Nested
    @DisplayName("constants")
    class ConstantsTests {

        @Test
        @DisplayName("MAX_RETRIES is 5")
        void maxRetries_isFive() {
            assertThat(OutboxPoller.MAX_RETRIES).isEqualTo(5);
        }

        @Test
        @DisplayName("BATCH_SIZE is 50")
        void batchSize_isFifty() {
            assertThat(OutboxPoller.BATCH_SIZE).isEqualTo(50);
        }

        @Test
        @DisplayName("getMaxRetries returns constant")
        void getMaxRetries_returnsConstant() {
            assertThat(poller.getMaxRetries()).isEqualTo(OutboxPoller.MAX_RETRIES);
        }

        @Test
        @DisplayName("getBatchSize returns constant")
        void getBatchSize_returnsConstant() {
            assertThat(poller.getBatchSize()).isEqualTo(OutboxPoller.BATCH_SIZE);
        }
    }
}

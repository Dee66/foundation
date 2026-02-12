package com.acmebank.onboarding.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.acmebank.onboarding.infrastructure.persistence.OutboxEvent.OutboxStatus;

@DisplayName("OutboxCleanupJob")
class OutboxCleanupJobTest {

    private final OutboxEventRepository repository = mock(OutboxEventRepository.class);

    @Nested
    @DisplayName("constructor")
    class ConstructorTests {

        @Test
        @DisplayName("accepts valid repository and default retention")
        void constructor_validRepository_succeeds() {
            OutboxCleanupJob job = new OutboxCleanupJob(repository);
            assertThat(job.getRetention()).isEqualTo(OutboxCleanupJob.DEFAULT_RETENTION);
        }

        @Test
        @DisplayName("rejects null repository")
        void constructor_nullRepository_throwsIllegalArgument() {
            assertThatThrownBy(() -> new OutboxCleanupJob(null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must not be null");
        }

        @Test
        @DisplayName("rejects null retention")
        void constructor_nullRetention_throwsIllegalArgument() {
            assertThatThrownBy(() -> new OutboxCleanupJob(repository, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Retention duration must be positive");
        }

        @Test
        @DisplayName("rejects zero retention")
        void constructor_zeroRetention_throwsIllegalArgument() {
            assertThatThrownBy(() -> new OutboxCleanupJob(repository, Duration.ZERO))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Retention duration must be positive");
        }

        @Test
        @DisplayName("rejects negative retention")
        void constructor_negativeRetention_throwsIllegalArgument() {
            assertThatThrownBy(() -> new OutboxCleanupJob(repository, Duration.ofDays(-1)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Retention duration must be positive");
        }

        @Test
        @DisplayName("accepts custom retention")
        void constructor_customRetention_storesValue() {
            Duration custom = Duration.ofDays(30);
            OutboxCleanupJob job = new OutboxCleanupJob(repository, custom);
            assertThat(job.getRetention()).isEqualTo(custom);
        }
    }

    @Nested
    @DisplayName("cleanupPublishedEvents")
    class CleanupTests {

        @Test
        @DisplayName("deletes published events older than retention period")
        void cleanupPublishedEvents_deletesOldEvents() {
            Duration retention = Duration.ofDays(7);
            OutboxCleanupJob job = new OutboxCleanupJob(repository, retention);
            when(repository.deleteByStatusAndPublishedAtBefore(any(), any())).thenReturn(5);

            job.cleanupPublishedEvents();

            verify(repository).deleteByStatusAndPublishedAtBefore(
                    eq(OutboxStatus.PUBLISHED), any(Instant.class));
        }

        @Test
        @DisplayName("default retention is 7 days")
        void defaultRetention_isSevenDays() {
            assertThat(OutboxCleanupJob.DEFAULT_RETENTION).isEqualTo(Duration.ofDays(7));
        }
    }
}

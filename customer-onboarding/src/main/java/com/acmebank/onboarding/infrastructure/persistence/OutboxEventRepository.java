package com.acmebank.onboarding.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository for outbox events.
 *
 * <p>The outbox poller queries for PENDING events, publishes them,
 * then marks them as PUBLISHED. A cleanup job deletes old published events.</p>
 */
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    /**
     * Finds pending events ordered by creation time, limited to a batch size.
     */
    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus status);

    /**
     * Deletes published events older than the given timestamp.
     *
     * @param status    the status to filter (PUBLISHED)
     * @param olderThan delete events published before this time
     * @return number of deleted events
     */
    @Modifying
    @Query("DELETE FROM OutboxEvent e WHERE e.status = :status AND e.publishedAt < :olderThan")
    int deleteByStatusAndPublishedAtBefore(
            @Param("status") OutboxEvent.OutboxStatus status,
            @Param("olderThan") Instant olderThan);
}

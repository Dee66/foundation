package com.acmebank.onboarding.domain.model;

import java.time.Instant;

/**
 * Interface for entities supporting soft deletion.
 *
 * Soft-deleted records retain a deletion timestamp (for audit/FICA/POPIA compliance)
 * and are excluded from queries via @SQLRestriction("deleted_at IS NULL").
 * Hibernate 6.3+ uses @SQLRestriction instead of the deprecated @Where.
 */
public interface SoftDeletable {

    /** Returns the soft-deletion timestamp, or null if active. */
    Instant getDeletedAt();

    void setDeletedAt(Instant deletedAt);

    /** Returns the user who performed the soft deletion, or null if active. */
    String getDeletedBy();

    void setDeletedBy(String deletedBy);

    default boolean isDeleted() {
        return getDeletedAt() != null;
    }
}

package com.acmebank.onboarding.domain.model;

import java.time.Instant;

/**
 * Interface for entities supporting soft deletion.
 *
 * <p>Soft-deleted records retain a deletion timestamp (for audit/FICA/POPIA compliance) and are
 * excluded from queries via @SQLRestriction("deleted_at IS NULL"). Hibernate 6.3+
 * uses @SQLRestriction instead of the deprecated @Where.
 */
public interface SoftDeletable {

  /** Returns the soft-deletion timestamp, or null if active. */
  Instant getDeletedAt();

  /**
   * Marks this entity as soft-deleted at the given instant.
   *
   * @param deletedAt the deletion timestamp
   */
  void setDeletedAt(Instant deletedAt);

  /** Returns the user who performed the soft deletion, or null if active. */
  String getDeletedBy();

  /**
   * Records the user who performed the soft deletion.
   *
   * @param deletedBy username or system identifier
   */
  void setDeletedBy(String deletedBy);

  /** Returns {@code true} if this entity has been soft-deleted. */
  default boolean isDeleted() {
    return getDeletedAt() != null;
  }
}

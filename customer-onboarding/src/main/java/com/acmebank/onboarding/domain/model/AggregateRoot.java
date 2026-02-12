package com.acmebank.onboarding.domain.model;

import jakarta.persistence.MappedSuperclass;

/**
 * Base class for DDD Aggregate Roots.
 *
 * <p>Extends {@link BaseEntity} to mark classes as aggregate roots in the domain model.
 * Domain event registration will be added when ADR-004 (Sync vs Async) is decided
 * and the domain model is defined.</p>
 *
 * <h3>Usage pattern:</h3>
 * <pre>{@code
 * @Entity
 * public class SomeAggregate extends AggregateRoot {
 *     // domain invariants and behaviour
 * }
 * }</pre>
 *
 * @see BaseEntity
 */
@MappedSuperclass
public abstract class AggregateRoot extends BaseEntity {

    protected AggregateRoot() {
        super();
    }
}

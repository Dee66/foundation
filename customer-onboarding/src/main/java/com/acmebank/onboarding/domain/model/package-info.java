/**
 * Domain model layer - entities, value objects, aggregate roots, and domain events.
 *
 * <p>Note: {@link com.acmebank.onboarding.domain.model.BaseEntity} uses JPA annotations
 * ({@code @MappedSuperclass}, {@code @Id}, etc.) for pragmatic persistence mapping. A pure
 * hexagonal approach would separate the domain model from JPA; this trade-off is intentional to
 * avoid mapping boilerplate at this stage. Revisit when the domain model is defined (post-ADR-003).
 */
package com.acmebank.onboarding.domain.model;

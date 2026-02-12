package com.acmebank.onboarding.domain.model;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marker annotation identifying a class as a DDD Aggregate Root.
 *
 * <p>Aggregates are consistency boundaries: all invariants within an aggregate
 * are enforced transactionally, while cross-aggregate consistency is eventually
 * consistent via domain events.</p>
 *
 * <p>Concrete aggregate types will be identified when the domain model is specified.
 * Until then, this annotation + {@link AggregateRoot} base class provide the
 * scaffolding so the team can start coding immediately on Day 1.</p>
 *
 * @see AggregateRoot
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Aggregate {

    /**
     * Optional name for the bounded context this aggregate belongs to.
     * Will be populated once bounded contexts are identified.
     */
    String boundedContext() default "";
}

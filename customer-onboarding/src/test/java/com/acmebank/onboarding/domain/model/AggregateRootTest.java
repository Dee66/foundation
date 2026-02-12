package com.acmebank.onboarding.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("AggregateRoot")
class AggregateRootTest {

    /** Concrete test implementation of AggregateRoot. */
    static class TestAggregate extends AggregateRoot {
    }

    @Test
    @DisplayName("extends BaseEntity")
    void extendsBaseEntity() {
        var aggregate = new TestAggregate();
        assertThat(aggregate).isInstanceOf(BaseEntity.class);
        // ID is null until JPA assigns it on persist
        assertThat(aggregate.getId()).isNull();
    }

    @Test
    @DisplayName("inherits audit fields from BaseEntity")
    void inheritsAuditFields() {
        var aggregate = new TestAggregate();
        // Version starts at null (not persisted yet)
        assertThat(aggregate.getVersion()).isNull();
    }
}

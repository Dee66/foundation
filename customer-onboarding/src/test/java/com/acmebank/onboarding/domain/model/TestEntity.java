package com.acmebank.onboarding.domain.model;

import java.time.Instant;

/**
 * Test-only entity for verifying BaseEntity, AggregateRoot, and SoftDeletable behaviour.
 *
 * <p>Lives in the test source tree — not deployed to production.
 */
class TestEntity extends BaseEntity implements SoftDeletable {

    private String name;
    private Instant deletedAt;
    private String deletedBy;

    TestEntity(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public Instant getDeletedAt() {
        return deletedAt;
    }

    @Override
    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }

    @Override
    public String getDeletedBy() {
        return deletedBy;
    }

    @Override
    public void setDeletedBy(String deletedBy) {
        this.deletedBy = deletedBy;
    }

    @Override
    public String toString() {
        return "TestEntity[id=" + getId() + ", name=" + name + "]";
    }
}

package com.acmebank.onboarding.domain.model;

import java.time.Instant;

import org.hibernate.annotations.SQLRestriction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Scaffolding entity for validating the JPA/repository layer
 * (audit fields, optimistic locking, soft deletes, CRUD, Flyway migrations).
 *
 */
@Entity
@Table(name = "test_entities")
@SQLRestriction("deleted_at IS NULL")
public class TestEntity extends BaseEntity implements SoftDeletable {

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "deleted_by")
    private String deletedBy;

    protected TestEntity() {
        // JPA requires a no-arg constructor
    }

    public TestEntity(String name) {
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

package com.capitec.onboarding.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.capitec.onboarding.application.port.out.TestEntityRepository;
import com.capitec.onboarding.domain.model.TestEntity;

/**
 * JPA adapter for TestEntityRepository. Spring Data generates the implementation.
 *
 */
@Repository
public interface JpaTestEntityRepository extends JpaRepository<TestEntity, UUID>, TestEntityRepository {
}

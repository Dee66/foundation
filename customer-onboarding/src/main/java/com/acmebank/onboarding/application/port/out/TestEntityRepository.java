package com.acmebank.onboarding.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.acmebank.onboarding.domain.model.TestEntity;

/**
 * Repository port for TestEntity persistence.
 *
 */
public interface TestEntityRepository {

    TestEntity save(TestEntity entity);

    Optional<TestEntity> findById(UUID id);

    List<TestEntity> findAll();

    void deleteById(UUID id);

    /**
     * Returns the count of non-deleted TestEntities.
     *
     * @return entity count
     */
    long count();
}

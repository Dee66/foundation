package com.acmebank.onboarding.application.service;

import com.acmebank.onboarding.application.port.out.TestEntityRepository;
import com.acmebank.onboarding.domain.model.TestEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Application service for TestEntity CRUD operations.
 *
 * <p>Proves the vertical slice: controller → service → repository port.
 */
@Service
public class TestEntityService {

  private static final Logger log = LoggerFactory.getLogger(TestEntityService.class);

  private final TestEntityRepository repository;

  public TestEntityService(TestEntityRepository repository) {
    this.repository = repository;
  }

  public TestEntity create(String name) {
    log.debug("Creating test entity with name: {}", name);
    TestEntity entity = new TestEntity(name);
    return repository.save(entity);
  }

  public Optional<TestEntity> findById(UUID id) {
    log.debug("Finding test entity by id: {}", id);
    return repository.findById(id);
  }

  public List<TestEntity> findAll() {
    log.debug("Listing all test entities");
    return repository.findAll();
  }

  public void delete(UUID id) {
    log.debug("Deleting test entity: {}", id);
    repository.deleteById(id);
  }
}

package com.acmebank.onboarding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.acmebank.onboarding.application.port.out.TestEntityRepository;
import com.acmebank.onboarding.domain.model.TestEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link TestEntityService}.
 */
@DisplayName("TestEntityService")
class TestEntityServiceTest {

  private TestEntityService service;
  private TestEntityRepository repository;

  @BeforeEach
  void setUp() {
    repository = mock(TestEntityRepository.class);
    service = new TestEntityService(repository);
  }

  @Test
  void create_persistsAndReturnsEntity() {
    TestEntity entity = new TestEntity("test");
    when(repository.save(any(TestEntity.class))).thenReturn(entity);

    TestEntity result = service.create("test");

    assertThat(result.getName()).isEqualTo("test");
    verify(repository).save(any(TestEntity.class));
  }

  @Test
  void findById_existingEntity_returnsPresent() {
    TestEntity entity = new TestEntity("test");
    UUID id = UUID.randomUUID();
    when(repository.findById(id)).thenReturn(Optional.of(entity));

    Optional<TestEntity> result = service.findById(id);

    assertThat(result).isPresent();
    assertThat(result.get().getName()).isEqualTo("test");
  }

  @Test
  void findById_nonExistent_returnsEmpty() {
    UUID id = UUID.randomUUID();
    when(repository.findById(id)).thenReturn(Optional.empty());

    assertThat(service.findById(id)).isEmpty();
  }

  @Test
  void findAll_returnsList() {
    when(repository.findAll()).thenReturn(
        List.of(new TestEntity("a"), new TestEntity("b")));

    List<TestEntity> result = service.findAll();

    assertThat(result).hasSize(2);
  }

  @Test
  void delete_delegatesToRepository() {
    UUID id = UUID.randomUUID();

    service.delete(id);

    verify(repository).deleteById(id);
  }
}

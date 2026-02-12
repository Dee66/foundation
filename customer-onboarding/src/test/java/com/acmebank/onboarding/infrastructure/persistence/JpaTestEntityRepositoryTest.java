package com.acmebank.onboarding.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.acmebank.onboarding.application.port.out.TestEntityRepository;
import com.acmebank.onboarding.domain.model.TestEntity;
import com.acmebank.onboarding.infrastructure.config.JpaAuditingConfig;

/**
 * Integration tests for JPA persistence (audit fields, locking, soft deletes, CRUD).
 *
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
@DisplayName("JPA Persistence Infrastructure")
class JpaTestEntityRepositoryTest {

    @Autowired
    private TestEntityRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Nested
    @DisplayName("CRUD Operations")
    class CrudOperations {

        @Test
        @DisplayName("save_newEntity_persistsAndGeneratesId")
        void save_newEntity_persistsAndGeneratesId() {
            TestEntity entity = new TestEntity("test-entity");

            TestEntity saved = repository.save(entity);

            assertThat(saved.getId()).isNotNull();
            assertThat(saved.getName()).isEqualTo("test-entity");
        }

        @Test
        @DisplayName("findById_existingEntity_returnsEntity")
        void findById_existingEntity_returnsEntity() {
            TestEntity entity = new TestEntity("findable");
            TestEntity saved = repository.save(entity);
            entityManager.flush();
            entityManager.clear();

            Optional<TestEntity> found = repository.findById(saved.getId());

            assertThat(found).isPresent();
            assertThat(found.get().getName()).isEqualTo("findable");
        }

        @Test
        @DisplayName("findById_nonExistentId_returnsEmpty")
        void findById_nonExistentId_returnsEmpty() {
            Optional<TestEntity> found = repository.findById(
                    java.util.UUID.randomUUID());

            assertThat(found).isEmpty();
        }

        @Test
        @DisplayName("findAll_multipleEntities_returnsAll")
        void findAll_multipleEntities_returnsAll() {
            repository.save(new TestEntity("first"));
            repository.save(new TestEntity("second"));
            repository.save(new TestEntity("third"));
            entityManager.flush();
            entityManager.clear();

            List<TestEntity> all = repository.findAll();

            assertThat(all).hasSize(3);
        }

        @Test
        @DisplayName("deleteById_existingEntity_removesFromDatabase")
        void deleteById_existingEntity_removesFromDatabase() {
            TestEntity saved = repository.save(new TestEntity("deletable"));
            entityManager.flush();

            repository.deleteById(saved.getId());
            entityManager.flush();
            entityManager.clear();

            assertThat(repository.findById(saved.getId())).isEmpty();
        }

        @Test
        @DisplayName("count_afterInserts_returnsCorrectCount")
        void count_afterInserts_returnsCorrectCount() {
            repository.save(new TestEntity("one"));
            repository.save(new TestEntity("two"));
            entityManager.flush();

            assertThat(repository.count()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Audit Fields")
    class AuditFields {

        @Test
        @DisplayName("save_newEntity_populatesCreatedAtAndUpdatedAt")
        void save_newEntity_populatesCreatedAtAndUpdatedAt() {
            Instant before = Instant.now();
            TestEntity saved = repository.save(new TestEntity("audited"));
            entityManager.flush();

            assertThat(saved.getCreatedAt()).isNotNull();
            assertThat(saved.getUpdatedAt()).isNotNull();
            assertThat(saved.getCreatedAt()).isAfterOrEqualTo(before);
            assertThat(saved.getUpdatedAt()).isAfterOrEqualTo(before);
        }

        @Test
        @DisplayName("save_newEntity_populatesCreatedByAndUpdatedBy")
        void save_newEntity_populatesCreatedByAndUpdatedBy() {
            TestEntity saved = repository.save(new TestEntity("audited-user"));
            entityManager.flush();

            assertThat(saved.getCreatedBy()).isEqualTo("system");
            assertThat(saved.getUpdatedBy()).isEqualTo("system");
        }

        @Test
        @DisplayName("save_updatedEntity_updatesOnlyUpdatedAt")
        void save_updatedEntity_updatesOnlyUpdatedAt() {
            TestEntity saved = repository.save(new TestEntity("original"));
            entityManager.flush();
            entityManager.clear();

            TestEntity loaded = repository.findById(saved.getId()).orElseThrow();
            Instant originalCreatedAt = loaded.getCreatedAt();

            loaded.setName("modified");
            repository.save(loaded);
            entityManager.flush();
            entityManager.clear();

            TestEntity updated = repository.findById(saved.getId()).orElseThrow();
            assertThat(updated.getCreatedAt()).isEqualTo(originalCreatedAt);
            assertThat(updated.getName()).isEqualTo("modified");
        }
    }

    @Nested
    @DisplayName("Optimistic Locking")
    class OptimisticLocking {

        @Test
        @DisplayName("save_newEntity_initializesVersionToZero")
        void save_newEntity_initializesVersionToZero() {
            TestEntity saved = repository.save(new TestEntity("versioned"));
            entityManager.flush();

            assertThat(saved.getVersion()).isEqualTo(0L);
        }

        @Test
        @DisplayName("save_updatedEntity_incrementsVersion")
        void save_updatedEntity_incrementsVersion() {
            TestEntity saved = repository.save(new TestEntity("versioned"));
            entityManager.flush();
            entityManager.clear();

            TestEntity loaded = repository.findById(saved.getId()).orElseThrow();
            loaded.setName("updated");
            repository.save(loaded);
            entityManager.flush();
            entityManager.clear();

            TestEntity updated = repository.findById(saved.getId()).orElseThrow();
            assertThat(updated.getVersion()).isEqualTo(1L);
        }
    }

    @Nested
    @DisplayName("Soft Delete")
    class SoftDelete {

        @Test
        @DisplayName("softDeletedEntity_notReturnedByFindAll")
        void softDeletedEntity_notReturnedByFindAll() {
            TestEntity entity = new TestEntity("soft-deletable");
            entity = repository.save(entity);
            entityManager.flush();

            // Soft-delete the entity
            entity.setDeletedAt(Instant.now());
            entity.setDeletedBy("admin");
            repository.save(entity);
            entityManager.flush();
            entityManager.clear();

            List<TestEntity> all = repository.findAll();
            assertThat(all).isEmpty();
        }

        @Test
        @DisplayName("softDeletedEntity_isDeletedReturnsTrue")
        void softDeletedEntity_isDeletedReturnsTrue() {
            TestEntity entity = new TestEntity("deletable");
            entity.setDeletedAt(Instant.now());
            entity.setDeletedBy("system");

            assertThat(entity.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("activeEntity_isDeletedReturnsFalse")
        void activeEntity_isDeletedReturnsFalse() {
            TestEntity entity = new TestEntity("active");

            assertThat(entity.isDeleted()).isFalse();
        }
    }

    @Nested
    @DisplayName("Entity Equality")
    class EntityEquality {

        @Test
        @DisplayName("twoEntitiesWithSameId_areEqual")
        void twoEntitiesWithSameId_areEqual() {
            TestEntity saved = repository.save(new TestEntity("entity-a"));
            entityManager.flush();
            entityManager.clear();

            TestEntity loaded = repository.findById(saved.getId()).orElseThrow();

            assertThat(saved).isEqualTo(loaded);
        }

        @Test
        @DisplayName("twoNewEntities_areNotEqual")
        void twoNewEntities_areNotEqual() {
            TestEntity a = new TestEntity("a");
            TestEntity b = new TestEntity("b");

            assertThat(a).isNotEqualTo(b);
        }
    }
}

package com.acmebank.onboarding.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("SoftDeletable and TestEntity")
class SoftDeletableTest {

    @Nested
    @DisplayName("SoftDeletable.isDeleted()")
    class IsDeletedTests {

        @Test
        @DisplayName("returns false for new entity")
        void isDeleted_newEntity_returnsFalse() {
            TestEntity entity = new TestEntity("active");
            assertThat(entity.isDeleted()).isFalse();
        }

        @Test
        @DisplayName("returns true after soft delete")
        void isDeleted_afterSoftDelete_returnsTrue() {
            TestEntity entity = new TestEntity("deleted");
            entity.setDeletedAt(Instant.now());
            assertThat(entity.isDeleted()).isTrue();
        }

        @Test
        @DisplayName("returns false after restore (setDeletedAt(null))")
        void isDeleted_afterRestore_returnsFalse() {
            TestEntity entity = new TestEntity("restored");
            entity.setDeletedAt(Instant.now());
            entity.setDeletedBy("admin");

            // Restore the entity
            entity.setDeletedAt(null);
            entity.setDeletedBy(null);

            assertThat(entity.isDeleted()).isFalse();
        }
    }

    @Nested
    @DisplayName("SoftDeletable fields")
    class SoftDeletableFieldTests {

        @Test
        @DisplayName("deletedAt and deletedBy are null on new entity")
        void newEntity_fieldsAreNull() {
            TestEntity entity = new TestEntity("new");
            assertThat(entity.getDeletedAt()).isNull();
            assertThat(entity.getDeletedBy()).isNull();
        }

        @Test
        @DisplayName("setDeletedBy stores the user who deleted")
        void setDeletedBy_storesUser() {
            TestEntity entity = new TestEntity("test");
            entity.setDeletedBy("admin-user");
            assertThat(entity.getDeletedBy()).isEqualTo("admin-user");
        }
    }

    @Nested
    @DisplayName("TestEntity")
    class TestEntityTests {

        @Test
        @DisplayName("constructor sets name")
        void constructor_setsName() {
            TestEntity entity = new TestEntity("my-name");
            assertThat(entity.getName()).isEqualTo("my-name");
        }

        @Test
        @DisplayName("setName updates name")
        void setName_updatesName() {
            TestEntity entity = new TestEntity("original");
            entity.setName("updated");
            assertThat(entity.getName()).isEqualTo("updated");
        }

        @Test
        @DisplayName("toString includes class name, id, and name")
        void toString_withIdAndName_formatsCorrectly() {
            TestEntity entity = new TestEntity("myEntity");
            String result = entity.toString();
            assertThat(result).startsWith("TestEntity[");
            assertThat(result).contains("myEntity");
            assertThat(result).contains("id=");
        }

        @Test
        @DisplayName("toString for new entity shows null id")
        void toString_newEntity_showsNullId() {
            TestEntity entity = new TestEntity("test");
            assertThat(entity.toString()).contains("id=null");
        }
    }
}

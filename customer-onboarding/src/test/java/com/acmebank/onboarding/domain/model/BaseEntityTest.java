package com.acmebank.onboarding.domain.model;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("BaseEntity")
class BaseEntityTest {

    @Nested
    @DisplayName("equals")
    class EqualsTests {

        @Test
        @DisplayName("same instance returns true (reflexive)")
        void equals_sameInstance_returnsTrue() {
            TestEntity entity = new TestEntity("test");
            assertThat(entity.equals(entity)).isTrue();
        }

        @Test
        @DisplayName("null returns false")
        void equals_null_returnsFalse() {
            TestEntity entity = new TestEntity("test");
            assertThat(entity.equals(null)).isFalse();
        }

        @Test
        @DisplayName("different type returns false")
        void equals_differentType_returnsFalse() {
            TestEntity entity = new TestEntity("test");
            assertThat(entity.equals("a string")).isFalse();
        }

        @Test
        @DisplayName("both null IDs returns false (transient entities are unique)")
        void equals_bothNullIds_returnsFalse() {
            TestEntity a = new TestEntity("a");
            TestEntity b = new TestEntity("b");
            // Two transient entities should NOT be equal even with same name
            assertThat(a).isNotEqualTo(b);
        }

        @Test
        @DisplayName("same non-null ID returns true")
        void equals_sameId_returnsTrue() throws Exception {
            UUID sharedId = UUID.randomUUID();
            TestEntity a = entityWithId("a", sharedId);
            TestEntity b = entityWithId("b", sharedId);
            assertThat(a).isEqualTo(b);
        }

        @Test
        @DisplayName("different non-null IDs returns false")
        void equals_differentIds_returnsFalse() throws Exception {
            TestEntity a = entityWithId("a", UUID.randomUUID());
            TestEntity b = entityWithId("b", UUID.randomUUID());
            assertThat(a).isNotEqualTo(b);
        }

        @Test
        @DisplayName("one null ID and one non-null ID returns false")
        void equals_oneNullId_returnsFalse() throws Exception {
            TestEntity transient_ = new TestEntity("transient");
            TestEntity persisted = entityWithId("persisted", UUID.randomUUID());
            assertThat(transient_).isNotEqualTo(persisted);
            assertThat(persisted).isNotEqualTo(transient_);
        }
    }

    @Nested
    @DisplayName("hashCode")
    class HashCodeTests {

        @Test
        @DisplayName("consistent across multiple invocations")
        void hashCode_consistentAcrossInvocations_returnsSameValue() {
            TestEntity entity = new TestEntity("test");
            int first = entity.hashCode();
            int second = entity.hashCode();
            int third = entity.hashCode();
            assertThat(first).isEqualTo(second).isEqualTo(third);
        }

        @Test
        @DisplayName("same for equal entities")
        void hashCode_equalEntities_sameHashCode() throws Exception {
            UUID sharedId = UUID.randomUUID();
            TestEntity a = entityWithId("a", sharedId);
            TestEntity b = entityWithId("b", sharedId);
            assertThat(a.hashCode()).isEqualTo(b.hashCode());
        }

        @Test
        @DisplayName("stable when ID is set after creation (safe for JPA lifecycle)")
        void hashCode_doesNotChangeWhenIdIsSet_remainsStable() throws Exception {
            TestEntity entity = new TestEntity("test");
            int beforeIdSet = entity.hashCode();
            setId(entity, UUID.randomUUID());
            int afterIdSet = entity.hashCode();
            assertThat(beforeIdSet).isEqualTo(afterIdSet);
        }

        @Test
        @DisplayName("entity usable as map key across state transitions")
        void hashCode_entityInSet_survivesIdAssignment() throws Exception {
            TestEntity entity = new TestEntity("test");
            Set<TestEntity> set = new HashSet<>();
            set.add(entity);

            // Simulate what JPA does: assign ID after persist
            setId(entity, UUID.randomUUID());

            assertThat(set).contains(entity);
        }
    }

    @Nested
    @DisplayName("toString")
    class ToStringTests {

        @Test
        @DisplayName("includes class name and null ID for transient entity")
        void toString_nullId_formatsGracefully() {
            TestEntity entity = new TestEntity("test");
            assertThat(entity.toString()).contains("TestEntity");
            assertThat(entity.toString()).contains("null");
        }

        @Test
        @DisplayName("includes class name, ID, and name for persisted entity")
        void toString_withId_formatsCorrectly() throws Exception {
            UUID id = UUID.randomUUID();
            TestEntity entity = entityWithId("myName", id);
            String result = entity.toString();
            assertThat(result).contains("TestEntity");
            assertThat(result).contains(id.toString());
            assertThat(result).contains("myName");
        }
    }

    @Nested
    @DisplayName("Getter defaults")
    class GetterTests {

        @Test
        @DisplayName("new entity has null defaults for all fields")
        void newEntity_allFieldsNull() {
            TestEntity entity = new TestEntity("test");
            assertThat(entity.getId()).isNull();
            assertThat(entity.getVersion()).isNull();
            assertThat(entity.getCreatedAt()).isNull();
            assertThat(entity.getUpdatedAt()).isNull();
            assertThat(entity.getCreatedBy()).isNull();
            assertThat(entity.getUpdatedBy()).isNull();
        }
    }

    // --- Helpers ---

    private static TestEntity entityWithId(String name, UUID id) throws Exception {
        TestEntity entity = new TestEntity(name);
        setId(entity, id);
        return entity;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field idField = BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
    }
}

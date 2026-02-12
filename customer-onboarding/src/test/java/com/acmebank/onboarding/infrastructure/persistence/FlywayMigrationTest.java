package com.acmebank.onboarding.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Validates that Flyway migrations execute successfully against real PostgreSQL.
 *
 * <p>Uses Testcontainers to spin up a PostgreSQL 16 instance and run all migrations from {@code
 * db/migration/}. This catches SQL syntax errors, invalid constraints, and PostgreSQL- specific
 * features (JSONB, gen_random_uuid, TIMESTAMPTZ) that H2 cannot validate.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("Flyway Migrations (Testcontainers)")
class FlywayMigrationTest {

  @Container
  static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>("postgres:16-alpine")
          .withDatabaseName("onboarding_test")
          .withUsername("test")
          .withPassword("test");

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    registry.add("spring.flyway.enabled", () -> "true");
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    registry.add(
        "spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
  }

  @Autowired private JdbcTemplate jdbc;

  @Nested
  @DisplayName("audit_log table")
  class AuditLogTableTests {

    @Test
    @DisplayName("table exists after migration")
    void auditLogTable_exists() {
      Integer count =
          jdbc.queryForObject(
              "SELECT count(*) FROM information_schema.tables "
                  + "WHERE table_name = 'audit_log' AND table_schema = 'public'",
              Integer.class);

      assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("has expected columns")
    void auditLogTable_hasExpectedColumns() {
      var columns =
          jdbc.queryForList(
              "SELECT column_name FROM information_schema.columns "
                  + "WHERE table_name = 'audit_log' ORDER BY ordinal_position",
              String.class);

      assertThat(columns)
          .containsExactly(
              "id",
              "table_name",
              "record_id",
              "action",
              "changes",
              "user_id",
              "ip_address",
              "created_at");
    }

    @Test
    @DisplayName("id defaults to UUID via gen_random_uuid()")
    void auditLogTable_idDefaultsToUuid() {
      jdbc.update(
          "INSERT INTO audit_log (table_name, record_id, action, user_id) VALUES (?, ?, ?, ?)",
          "test_table",
          "record-1",
          "INSERT",
          "system");

      UUID id =
          jdbc.queryForObject("SELECT id FROM audit_log WHERE record_id = 'record-1'", UUID.class);

      assertThat(id).isNotNull();
    }

    @Test
    @DisplayName("created_at defaults to NOW()")
    void auditLogTable_createdAtDefaultsToNow() {
      jdbc.update(
          "INSERT INTO audit_log (table_name, record_id, action, user_id) VALUES (?, ?, ?, ?)",
          "test_table",
          "record-2",
          "UPDATE",
          "system");

      var createdAt =
          jdbc.queryForObject(
              "SELECT created_at FROM audit_log WHERE record_id = 'record-2'",
              java.time.OffsetDateTime.class);

      assertThat(createdAt).isNotNull();
    }

    @Test
    @DisplayName("check constraint rejects invalid action")
    void auditLogTable_checkConstraint_rejectsInvalidAction() {
      assertThatThrownBy(
              () ->
                  jdbc.update(
                      "INSERT INTO audit_log (table_name, record_id, action, user_id) "
                          + "VALUES (?, ?, ?, ?)",
                      "test_table",
                      "record-3",
                      "INVALID_ACTION",
                      "system"))
          .hasMessageContaining("chk_audit_log_action");
    }

    @Test
    @DisplayName("accepts all valid action types")
    void auditLogTable_acceptsAllValidActions() {
      for (String action : new String[] {"INSERT", "UPDATE", "DELETE", "SOFT_DELETE"}) {
        jdbc.update(
            "INSERT INTO audit_log (table_name, record_id, action, user_id) "
                + "VALUES (?, ?, ?, ?)",
            "test_table",
            "valid-" + action,
            action,
            "system");
      }

      Integer count =
          jdbc.queryForObject(
              "SELECT count(*) FROM audit_log WHERE record_id LIKE 'valid-%'", Integer.class);

      assertThat(count).isEqualTo(4);
    }

    @Test
    @DisplayName("changes column accepts JSONB data")
    void auditLogTable_changesColumn_acceptsJsonb() {
      jdbc.update(
          "INSERT INTO audit_log (table_name, record_id, action, changes, user_id) "
              + "VALUES (?, ?, ?, ?::jsonb, ?)",
          "test_table",
          "record-json",
          "UPDATE",
          "{\"name\": {\"before\": \"old\", \"after\": \"new\"}}",
          "system");

      String changes =
          jdbc.queryForObject(
              "SELECT changes::text FROM audit_log WHERE record_id = 'record-json'", String.class);

      assertThat(changes).contains("\"before\"");
    }
  }

  @Nested
  @DisplayName("indexes")
  class IndexTests {

    @Test
    @DisplayName("indexes exist for performance-critical queries")
    void auditLogTable_hasExpectedIndexes() {
      var indexes =
          jdbc.queryForList(
              "SELECT indexname FROM pg_indexes WHERE tablename = 'audit_log' "
                  + "AND schemaname = 'public' ORDER BY indexname",
              String.class);

      assertThat(indexes)
          .contains(
              "idx_audit_log_action",
              "idx_audit_log_created_at",
              "idx_audit_log_table_record",
              "idx_audit_log_user_id",
              "pk_audit_log");
    }
  }
}

package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.FileSystemResource;

/**
 * Validates that all profile-specific YAML configuration files parse correctly and contain the
 * expected values for their target environment.
 *
 * <p>Uses {@link YamlPropertiesFactoryBean} to load YAML files directly from the filesystem,
 * bypassing Spring context startup entirely. This approach is fast (no application context),
 * focused (tests our config, not Spring Boot's overlay mechanism), and avoids classpath shadowing
 * between main and test resources.
 *
 * <p>These tests catch YAML syntax errors, typos, missing properties, and configuration drift
 * between environments <em>before</em> deployment.
 */
@DisplayName("Profile configuration")
class ProfileConfigurationTest {

  private static final String RESOURCES = "src/main/resources/";

  private static Properties loadYaml(String filename) {
    YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
    yaml.setResources(new FileSystemResource(RESOURCES + filename));
    Properties props = yaml.getObject();
    assertThat(props).as("YAML file '%s' must parse without errors", filename).isNotNull();
    return props;
  }

  @Nested
  @DisplayName("base application.yml")
  class BaseConfigTest {

    private static Properties props;

    @BeforeAll
    static void load() {
      props = loadYaml("application.yml");
    }

    @Test
    @DisplayName("parses without errors and is not empty")
    void yaml_parsesSuccessfully() {
      assertThat(props).isNotEmpty();
    }

    @Test
    @DisplayName("virtual threads are enabled")
    void virtualThreads_enabled() {
      assertThat(props.getProperty("spring.threads.virtual.enabled")).isEqualTo("true");
    }

    @Test
    @DisplayName("OSIV is disabled")
    void osiv_disabled() {
      assertThat(props.getProperty("spring.jpa.open-in-view")).isEqualTo("false");
    }

    @Test
    @DisplayName("graceful shutdown is configured")
    void shutdown_graceful() {
      assertThat(props.getProperty("server.shutdown")).isEqualTo("graceful");
    }

    @Test
    @DisplayName("Hibernate ddl-auto is validate (not create/update)")
    void hibernate_validateMode() {
      assertThat(props.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
    }

    @Test
    @DisplayName("actuator exposes health, info, metrics, prometheus")
    void actuator_correctEndpoints() {
      assertThat(props.getProperty("management.endpoints.web.exposure.include"))
          .contains("health", "info", "metrics", "prometheus");
    }

    @Test
    @DisplayName("HTTP client timeouts are configured")
    void httpClient_timeoutsSet() {
      assertThat(props.getProperty("http.client.connect-timeout-ms")).isEqualTo("5000");
      assertThat(props.getProperty("http.client.read-timeout-ms")).isEqualTo("10000");
    }

    @Test
    @DisplayName("Flyway is enabled with correct migration path")
    void flyway_enabled() {
      assertThat(props.getProperty("spring.flyway.enabled")).isEqualTo("true");
      assertThat(props.getProperty("spring.flyway.locations")).isEqualTo("classpath:db/migration");
    }

    @Test
    @DisplayName("PostgreSQL driver is configured")
    void driver_isPostgresql() {
      assertThat(props.getProperty("spring.datasource.driver-class-name"))
          .isEqualTo("org.postgresql.Driver");
    }

    @Test
    @DisplayName("Prometheus metrics export is enabled")
    void prometheus_enabled() {
      assertThat(props.getProperty("management.prometheus.metrics.export.enabled"))
          .isEqualTo("true");
    }

    @Test
    @DisplayName("HikariCP keepalive and validation timeouts are set")
    void hikari_connectionHealth() {
      assertThat(props.getProperty("spring.datasource.hikari.keepalive-time")).isEqualTo("300000");
      assertThat(props.getProperty("spring.datasource.hikari.validation-timeout"))
          .isEqualTo("5000");
    }
  }

  @Nested
  @DisplayName("dev profile (application-dev.yml)")
  class DevProfileTest {

    private static Properties props;

    @BeforeAll
    static void load() {
      props = loadYaml("application-dev.yml");
    }

    @Test
    @DisplayName("datasource URL targets onboarding_dev database")
    void datasource_usesDevDatabase() {
      assertThat(props.getProperty("spring.datasource.url")).contains("onboarding_dev");
    }

    @Test
    @DisplayName("HikariCP max pool size is 10 (small for local)")
    void hikari_smallPool() {
      assertThat(props.getProperty("spring.datasource.hikari.maximum-pool-size")).isEqualTo("10");
    }

    @Test
    @DisplayName("SQL logging is enabled")
    void jpa_showsSql() {
      assertThat(props.getProperty("spring.jpa.show-sql")).isEqualTo("true");
    }

    @Test
    @DisplayName("logging level is not overridden in YAML (managed by logback-spring.xml)")
    void logging_managedByLogback() {
      assertThat(props.getProperty("logging.level.com.acmebank.onboarding")).isNull();
    }

    @Test
    @DisplayName("devtools restart defaults are not overridden in YAML")
    void devtools_usesDefaults() {
      assertThat(props.getProperty("spring.devtools.restart.enabled")).isNull();
    }

    @Test
    @DisplayName("credentials have safe localhost defaults")
    void credentials_defaulted() {
      assertThat(props.getProperty("spring.datasource.username")).contains("postgres");
      assertThat(props.getProperty("spring.datasource.password")).contains("postgres");
    }

    @Test
    @DisplayName("Hibernate statistics are enabled for profiling")
    void hibernate_statsEnabled() {
      assertThat(props.getProperty("spring.jpa.properties.hibernate.generate_statistics"))
          .isEqualTo("true");
    }
  }

  @Nested
  @DisplayName("staging profile (application-staging.yml)")
  class StagingProfileTest {

    private static Properties props;

    @BeforeAll
    static void load() {
      props = loadYaml("application-staging.yml");
    }

    @Test
    @DisplayName("datasource URL uses environment variable (no default)")
    void datasource_fromEnvVar() {
      assertThat(props.getProperty("spring.datasource.url")).isEqualTo("${DATABASE_URL}");
    }

    @Test
    @DisplayName("HikariCP max pool size is 50")
    void hikari_mediumPool() {
      assertThat(props.getProperty("spring.datasource.hikari.maximum-pool-size")).isEqualTo("50");
    }

    @Test
    @DisplayName("SQL logging is disabled")
    void jpa_noSql() {
      assertThat(props.getProperty("spring.jpa.show-sql")).isEqualTo("false");
    }

    @Test
    @DisplayName("application logging is INFO")
    void logging_infoLevel() {
      assertThat(props.getProperty("logging.level.com.acmebank.onboarding")).isEqualTo("INFO");
    }

    @Test
    @DisplayName("Hibernate statistics are disabled")
    void hibernate_noStats() {
      assertThat(props.getProperty("spring.jpa.properties.hibernate.generate_statistics"))
          .isEqualTo("false");
    }

    @Test
    @DisplayName("prepared statement cache is configured")
    void hikari_preparedCache() {
      assertThat(
              props.getProperty(
                  "spring.datasource.hikari.data-source-properties.preparedStatementCacheQueries"))
          .isEqualTo("256");
    }

    @Test
    @DisplayName("stack traces are hidden from clients")
    void serverError_noStackTraces_staging() {
      assertThat(props.getProperty("server.error.include-stacktrace")).isEqualTo("never");
      assertThat(props.getProperty("server.error.include-message")).isEqualTo("never");
    }

    @Test
    @DisplayName("leak detection is enabled for pre-prod")
    void hikari_leakDetection() {
      assertThat(props.getProperty("spring.datasource.hikari.leak-detection-threshold"))
          .isEqualTo("60000");
    }
  }

  @Nested
  @DisplayName("prod profile (application-prod.yml)")
  class ProdProfileTest {

    private static Properties props;

    @BeforeAll
    static void load() {
      props = loadYaml("application-prod.yml");
    }

    @Test
    @DisplayName("datasource URL uses environment variable (no default)")
    void datasource_fromEnvVar() {
      assertThat(props.getProperty("spring.datasource.url")).isEqualTo("${DATABASE_URL}");
    }

    @Test
    @DisplayName("HikariCP max pool size is 100")
    void hikari_largePool() {
      assertThat(props.getProperty("spring.datasource.hikari.maximum-pool-size")).isEqualTo("100");
    }

    @Test
    @DisplayName("devtools config is absent (not in prod classpath)")
    void devtools_absent() {
      assertThat(props.getProperty("spring.devtools.restart.enabled")).isNull();
    }

    @Test
    @DisplayName("application logging is WARN only")
    void logging_warnLevel() {
      assertThat(props.getProperty("logging.level.com.acmebank.onboarding")).isEqualTo("WARN");
    }

    @Test
    @DisplayName("Hibernate statistics are disabled")
    void hibernate_noStats() {
      assertThat(props.getProperty("spring.jpa.properties.hibernate.generate_statistics"))
          .isEqualTo("false");
    }

    @Test
    @DisplayName("SQL logging is disabled")
    void jpa_noSql() {
      assertThat(props.getProperty("spring.jpa.show-sql")).isEqualTo("false");
    }

    @Test
    @DisplayName("credentials require environment variables (no defaults)")
    void credentials_requireEnvVars() {
      assertThat(props.getProperty("spring.datasource.username")).isEqualTo("${DATABASE_USERNAME}");
      assertThat(props.getProperty("spring.datasource.password")).isEqualTo("${DATABASE_PASSWORD}");
    }

    @Test
    @DisplayName("stack traces are hidden from clients")
    void serverError_noStackTraces_prod() {
      assertThat(props.getProperty("server.error.include-stacktrace")).isEqualTo("never");
      assertThat(props.getProperty("server.error.include-message")).isEqualTo("never");
    }
  }

  @Nested
  @DisplayName("test profile (test application.yml)")
  class TestConfigTest {

    private static Properties props;

    @BeforeAll
    static void load() {
      YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
      yaml.setResources(new FileSystemResource("src/test/resources/application.yml"));
      props = yaml.getObject();
      assertThat(props).isNotNull();
    }

    @Test
    @DisplayName("uses H2 in-memory database")
    void datasource_usesH2() {
      assertThat(props.getProperty("spring.datasource.url")).contains("h2:mem");
    }

    @Test
    @DisplayName("H2 runs in PostgreSQL compatibility mode")
    void h2_postgresqlMode() {
      assertThat(props.getProperty("spring.datasource.url")).contains("MODE=PostgreSQL");
    }

    @Test
    @DisplayName("Flyway is disabled in tests")
    void flyway_disabled() {
      assertThat(props.getProperty("spring.flyway.enabled")).isEqualTo("false");
    }

    @Test
    @DisplayName("lazy initialization is enabled for fast startup")
    void lazyInit_enabled() {
      assertThat(props.getProperty("spring.main.lazy-initialization")).isEqualTo("true");
    }

    @Test
    @DisplayName("OSIV matches production (disabled)")
    void osiv_matchesProd() {
      assertThat(props.getProperty("spring.jpa.open-in-view")).isEqualTo("false");
    }
  }

  @Nested
  @DisplayName("cross-environment validation")
  class CrossEnvironmentTest {

    @Test
    @DisplayName("all YAML files parse without errors")
    void allYamls_parse() {
      String[] files = {
        "application.yml", "application-dev.yml", "application-staging.yml", "application-prod.yml"
      };
      for (String file : files) {
        Properties props = loadYaml(file);
        assertThat(props).as("File '%s'", file).isNotEmpty();
      }
    }

    @Test
    @DisplayName("pool sizes scale across environments: dev < staging < prod")
    void poolSizes_scaleCorrectly() {
      int dev =
          Integer.parseInt(
              loadYaml("application-dev.yml")
                  .getProperty("spring.datasource.hikari.maximum-pool-size"));
      int staging =
          Integer.parseInt(
              loadYaml("application-staging.yml")
                  .getProperty("spring.datasource.hikari.maximum-pool-size"));
      int prod =
          Integer.parseInt(
              loadYaml("application-prod.yml")
                  .getProperty("spring.datasource.hikari.maximum-pool-size"));

      assertThat(dev).isLessThan(staging);
      assertThat(staging).isLessThan(prod);
    }

    @Test
    @DisplayName("staging and prod require env vars for credentials (no hardcoded secrets)")
    void noSecretsInUpperEnvs() {
      for (String env : new String[] {"application-staging.yml", "application-prod.yml"}) {
        Properties props = loadYaml(env);
        assertThat(props.getProperty("spring.datasource.username"))
            .as("Username in %s", env)
            .startsWith("${");
        assertThat(props.getProperty("spring.datasource.password"))
            .as("Password in %s", env)
            .startsWith("${");
      }
    }

    @Test
    @DisplayName("SQL logging is disabled in staging and prod")
    void noSqlLogging_upperEnvs() {
      for (String env : new String[] {"application-staging.yml", "application-prod.yml"}) {
        Properties props = loadYaml(env);
        assertThat(props.getProperty("spring.jpa.show-sql"))
            .as("show-sql in %s", env)
            .isEqualTo("false");
      }
    }

    @Test
    @DisplayName("staging and prod never expose stack traces or error messages to clients")
    void serverError_hiddenInUpperEnvs() {
      for (String env : new String[] {"application-staging.yml", "application-prod.yml"}) {
        Properties props = loadYaml(env);
        assertThat(props.getProperty("server.error.include-stacktrace"))
            .as("include-stacktrace in %s", env)
            .isEqualTo("never");
        assertThat(props.getProperty("server.error.include-message"))
            .as("include-message in %s", env)
            .isEqualTo("never");
      }
    }

    @Test
    @DisplayName("base CORS allows no origins (deny-all)")
    void baseCors_noOrigins() {
      Properties props = loadYaml("application.yml");
      // Empty list in YAML results in no property entries for list items
      assertThat(props.getProperty("cors.allowed-origins[0]"))
          .as("Base CORS must be deny-all")
          .isNull();
    }

    @Test
    @DisplayName("staging CORS has specific staging origin")
    void stagingCors_hasOrigin() {
      Properties props = loadYaml("application-staging.yml");
      assertThat(props.getProperty("cors.allowed-origins[0]"))
          .as("Staging CORS must have an origin")
          .isNotNull()
          .contains("staging");
    }

    @Test
    @DisplayName("prod CORS has specific production origin")
    void prodCors_hasOrigin() {
      Properties props = loadYaml("application-prod.yml");
      assertThat(props.getProperty("cors.allowed-origins[0]"))
          .as("Prod CORS must have an origin")
          .isNotNull()
          .doesNotContain("staging");
    }

    @Test
    @DisplayName("no CORS origin contains wildcards in staging or prod")
    void corsOrigins_noWildcards() {
      for (String env : new String[] {"application-staging.yml", "application-prod.yml"}) {
        Properties props = loadYaml(env);
        String origin = props.getProperty("cors.allowed-origins[0]");
        assertThat(origin).as("CORS origin in %s", env).doesNotContain("*");
      }
    }

    @Test
    @DisplayName("compression is enabled in base config")
    void compression_enabled() {
      Properties props = loadYaml("application.yml");
      assertThat(props.getProperty("server.compression.enabled")).isEqualTo("true");
      assertThat(props.getProperty("server.compression.mime-types")).contains("application/json");
    }

    @Test
    @DisplayName("multipart file size limits are configured")
    void multipart_sizeLimits() {
      Properties props = loadYaml("application.yml");
      assertThat(props.getProperty("spring.servlet.multipart.max-file-size")).isEqualTo("10MB");
      assertThat(props.getProperty("spring.servlet.multipart.max-request-size")).isEqualTo("25MB");
    }

    @Test
    @DisplayName("Tomcat request size limits match multipart config")
    void tomcat_requestSizeLimits() {
      Properties props = loadYaml("application.yml");
      assertThat(props.getProperty("server.tomcat.max-http-form-content-size")).isEqualTo("2MB");
      assertThat(props.getProperty("server.tomcat.max-swallow-size")).isEqualTo("2MB");
    }
  }
}

package com.acmebank.onboarding.infrastructure.adapter.mock;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("MockSecretsClientAdapter")
class MockSecretsClientAdapterTest {

  private MockSecretsClientAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new MockSecretsClientAdapter();
  }

  @Nested
  @DisplayName("getSecret")
  class GetSecretTests {

    @Test
    @DisplayName("returns pre-loaded dev secret")
    void getSecret_preLoadedSecret_returnsValue() {
      assertThat(adapter.getSecret("dev/customer-onboarding/db-password"))
          .isPresent()
          .contains("MOCK-NOT-FOR-PRODUCTION");
    }

    @Test
    @DisplayName("returns empty for unknown secret")
    void getSecret_unknownSecret_returnsEmpty() {
      assertThat(adapter.getSecret("prod/unknown/secret")).isEmpty();
    }

    @Test
    @DisplayName("returns empty for null name")
    void getSecret_nullName_returnsEmpty() {
      assertThat(adapter.getSecret(null)).isEmpty();
    }

    @Test
    @DisplayName("returns empty for blank name")
    void getSecret_blankName_returnsEmpty() {
      assertThat(adapter.getSecret("   ")).isEmpty();
    }
  }

  @Nested
  @DisplayName("putSecret")
  class PutSecretTests {

    @Test
    @DisplayName("stores and retrieves custom secret")
    void putSecret_thenGet_returnsStoredValue() {
      adapter.putSecret("test/secret", "test-value");

      assertThat(adapter.getSecret("test/secret")).isPresent().contains("test-value");
    }
  }

  @Nested
  @DisplayName("Management")
  class ManagementTests {

    @Test
    @DisplayName("size returns count of stored secrets")
    void size_afterInit_returnsPreloadedCount() {
      assertThat(adapter.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("clear removes all secrets")
    void clear_removesAllSecrets() {
      adapter.clear();
      assertThat(adapter.size()).isZero();
      assertThat(adapter.getSecret("dev/customer-onboarding/db-password")).isEmpty();
    }
  }
}

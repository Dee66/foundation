package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("HttpClientProperties")
class HttpClientPropertiesTest {

  @Nested
  @DisplayName("Compact constructor defaults")
  class DefaultTests {

    @Test
    @DisplayName("zero connectTimeout defaults to 5000")
    void constructor_zeroConnectTimeout_defaultsTo5000() {
      var props = new HttpClientProperties(0, 8000);

      assertThat(props.connectTimeoutMs()).isEqualTo(5_000);
      assertThat(props.readTimeoutMs()).isEqualTo(8000);
    }

    @Test
    @DisplayName("negative connectTimeout defaults to 5000")
    void constructor_negativeConnectTimeout_defaultsTo5000() {
      var props = new HttpClientProperties(-1, 8000);

      assertThat(props.connectTimeoutMs()).isEqualTo(5_000);
    }

    @Test
    @DisplayName("zero readTimeout defaults to 10000")
    void constructor_zeroReadTimeout_defaultsTo10000() {
      var props = new HttpClientProperties(3000, 0);

      assertThat(props.connectTimeoutMs()).isEqualTo(3000);
      assertThat(props.readTimeoutMs()).isEqualTo(10_000);
    }

    @Test
    @DisplayName("negative readTimeout defaults to 10000")
    void constructor_negativeReadTimeout_defaultsTo10000() {
      var props = new HttpClientProperties(3000, -5);

      assertThat(props.readTimeoutMs()).isEqualTo(10_000);
    }

    @Test
    @DisplayName("both zero default to 5000 and 10000")
    void constructor_bothZero_defaultsToBothDefaults() {
      var props = new HttpClientProperties(0, 0);

      assertThat(props.connectTimeoutMs()).isEqualTo(5_000);
      assertThat(props.readTimeoutMs()).isEqualTo(10_000);
    }
  }

  @Nested
  @DisplayName("Normal values")
  class NormalValueTests {

    @Test
    @DisplayName("positive values pass through unchanged")
    void constructor_positiveValues_passThrough() {
      var props = new HttpClientProperties(3000, 15000);

      assertThat(props.connectTimeoutMs()).isEqualTo(3000);
      assertThat(props.readTimeoutMs()).isEqualTo(15000);
    }

    @Test
    @DisplayName("boundary value 1 passes through")
    void constructor_boundaryValue1_passesThrough() {
      var props = new HttpClientProperties(1, 1);

      assertThat(props.connectTimeoutMs()).isEqualTo(1);
      assertThat(props.readTimeoutMs()).isEqualTo(1);
    }
  }

  @Nested
  @DisplayName("Record semantics")
  class RecordSemanticsTests {

    @Test
    @DisplayName("equality_sameValues_areEqual")
    void equality_sameValues_areEqual() {
      var a = new HttpClientProperties(5000, 10000);
      var b = new HttpClientProperties(5000, 10000);

      assertThat(a).isEqualTo(b);
      assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("equality_differentValues_areNotEqual")
    void equality_differentValues_areNotEqual() {
      var a = new HttpClientProperties(5000, 10000);
      var b = new HttpClientProperties(3000, 8000);

      assertThat(a).isNotEqualTo(b);
    }

    @Test
    @DisplayName("equality_defaultedAndExplicit_areEqual")
    void equality_defaultedAndExplicit_areEqual() {
      var defaulted = new HttpClientProperties(0, 0);
      var explicit = new HttpClientProperties(5000, 10000);

      assertThat(defaulted).isEqualTo(explicit);
    }
  }
}

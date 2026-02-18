package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("PagedResponse")
class PagedResponseTest {

  @Nested
  @DisplayName("of factory")
  class OfTests {

    @Test
    @DisplayName("calculates pagination for first page")
    void of_firstPage_correctMetadata() {
      PagedResponse<String> response = PagedResponse.of(List.of("a", "b", "c"), 0, 3, 10);

      assertThat(response.content()).containsExactly("a", "b", "c");
      assertThat(response.page()).isZero();
      assertThat(response.size()).isEqualTo(3);
      assertThat(response.totalElements()).isEqualTo(10);
      assertThat(response.totalPages()).isEqualTo(4);
      assertThat(response.first()).isTrue();
      assertThat(response.last()).isFalse();
    }

    @Test
    @DisplayName("calculates pagination for last page")
    void of_lastPage_markedAsLast() {
      PagedResponse<String> response = PagedResponse.of(List.of("d"), 3, 3, 10);

      assertThat(response.page()).isEqualTo(3);
      assertThat(response.first()).isFalse();
      assertThat(response.last()).isTrue();
    }

    @Test
    @DisplayName("calculates pagination for middle page")
    void of_middlePage_neitherFirstNorLast() {
      PagedResponse<String> response = PagedResponse.of(List.of("b", "c"), 1, 2, 6);

      assertThat(response.first()).isFalse();
      assertThat(response.last()).isFalse();
      assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    @DisplayName("handles null content as empty list")
    void of_nullContent_emptyList() {
      PagedResponse<String> response = PagedResponse.of(null, 0, 10, 0);

      assertThat(response.content()).isEmpty();
    }

    @Test
    @DisplayName("rejects zero size")
    void of_zeroSize_throwsIllegalArgument() {
      assertThatThrownBy(() -> PagedResponse.of(List.of(), 0, 0, 0))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("size");
    }

    @Test
    @DisplayName("content is immutable")
    void of_content_isImmutable() {
      PagedResponse<String> response = PagedResponse.of(List.of("a", "b"), 0, 10, 2);

      org.assertj.core.api.Assertions.assertThatThrownBy(() -> response.content().add("c"))
          .isInstanceOf(UnsupportedOperationException.class);
    }
  }

  @Nested
  @DisplayName("empty factory")
  class EmptyTests {

    @Test
    @DisplayName("creates empty page with correct metadata")
    void empty_correctMetadata() {
      PagedResponse<String> response = PagedResponse.empty(20);

      assertThat(response.content()).isEmpty();
      assertThat(response.page()).isZero();
      assertThat(response.size()).isEqualTo(20);
      assertThat(response.totalElements()).isZero();
      assertThat(response.totalPages()).isZero();
      assertThat(response.first()).isTrue();
      assertThat(response.last()).isTrue();
    }
  }

  @Nested
  @DisplayName("generic type support")
  class GenericTests {

    @Test
    @DisplayName("works with record types")
    void of_recordType_works() {
      record Item(String name, int value) {}

      PagedResponse<Item> response = PagedResponse.of(List.of(new Item("test", 42)), 0, 10, 1);

      assertThat(response.content()).hasSize(1);
      assertThat(response.content().getFirst().name()).isEqualTo("test");
    }
  }

  @Nested
  @DisplayName("input validation")
  class ValidationTests {

    @Test
    @DisplayName("rejects negative page number")
    void of_negativePage_throwsIllegalArgument() {
      assertThatThrownBy(() -> PagedResponse.of(List.of(), -1, 10, 0))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("page");
    }

    @Test
    @DisplayName("rejects negative size")
    void of_negativeSize_throwsIllegalArgument() {
      assertThatThrownBy(() -> PagedResponse.of(List.of(), 0, -1, 0))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("size");
    }

    @Test
    @DisplayName("rejects negative totalElements")
    void of_negativeTotalElements_throwsIllegalArgument() {
      assertThatThrownBy(() -> PagedResponse.of(List.of(), 0, 10, -5))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("totalElements");
    }
  }
}

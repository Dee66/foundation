package com.acmebank.onboarding.infrastructure.web;

import java.util.List;

import org.springframework.data.domain.Page;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Generic paginated response wrapper for list endpoints.
 *
 * <p>Controllers map Spring Data's {@code Page<T>} into this record for a consistent JSON shape
 * that frontends can consume with a single paginated list component.
 *
 * <h3>JSON shape:</h3>
 *
 * <pre>{@code
 * {
 *   "content": [...],
 *   "page": 0,
 *   "size": 20,
 *   "totalElements": 142,
 *   "totalPages": 8,
 *   "first": true,
 *   "last": false
 * }
 * }</pre>
 *
 * <h3>Usage in controller:</h3>
 *
 * <pre>{@code
 * @GetMapping
 * public ApiResponse<PagedResponse<CustomerSummary>> list(Pageable pageable) {
 *     Page<CustomerSummary> page = service.findAll(pageable);
 *     return ApiResponse.ok(PagedResponse.from(page));
 * }
 * }</pre>
 *
 * @param <T> type of the list elements
 * @param content the page content
 * @param page zero-based page number
 * @param size page size (elements per page)
 * @param totalElements total number of elements across all pages
 * @param totalPages total number of pages
 * @param first whether this is the first page
 * @param last whether this is the last page
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PagedResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean first,
    boolean last) {
  /** Copies content list on construction. */
  public PagedResponse {
    content = content != null ? List.copyOf(content) : List.of();
  }

  /**
   * Converts a Spring Data {@code Page<T>} into this response shape.
   *
   * @param springPage the Spring Data page
   */
  public static <T> PagedResponse<T> from(Page<T> springPage) {
    return new PagedResponse<>(
        springPage.getContent(),
        springPage.getNumber(),
        springPage.getSize(),
        springPage.getTotalElements(),
        springPage.getTotalPages(),
        springPage.isFirst(),
        springPage.isLast());
  }

  /**
   * Manual construction for non-JPA data sources.
   *
   * @param content page content
   * @param page zero-based page number
   * @param size page size
   * @param totalElements total elements
   */
  public static <T> PagedResponse<T> of(List<T> content, int page, int size, long totalElements) {
    if (page < 0) {
      throw new IllegalArgumentException("page must not be negative");
    }
    if (size <= 0) {
      throw new IllegalArgumentException("size must be positive");
    }
    if (totalElements < 0) {
      throw new IllegalArgumentException("totalElements must not be negative");
    }
    int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;
    boolean isFirst = page == 0;
    boolean isLast = page >= totalPages - 1;
    return new PagedResponse<>(
        content,
        page,
        size,
        totalElements,
        totalPages,
        isFirst,
        isLast);
  }

  /** Empty page with the given page size. */
  public static <T> PagedResponse<T> empty(int size) {
    return new PagedResponse<>(List.of(), 0, size, 0, 0, true, true);
  }
}

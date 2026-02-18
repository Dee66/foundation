package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.acmebank.onboarding.application.port.out.IdempotencyStore.IdempotencyRecord;
import com.acmebank.onboarding.infrastructure.adapter.mock.MockIdempotencyStoreAdapter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.util.ContentCachingRequestWrapper;

@DisplayName("IdempotencyFilter")
class IdempotencyFilterTest {

  private MockIdempotencyStoreAdapter store;
  private IdempotencyFilter filter;
  private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

  @BeforeEach
  void setUp() {
    store = new MockIdempotencyStoreAdapter();
    filter = new IdempotencyFilter(store, objectMapper);
  }

  @Test
  @DisplayName("constructor rejects null store")
  void constructor_nullStore_throwsNullPointerException() {
    assertThatThrownBy(() -> new IdempotencyFilter(null, objectMapper))
        .isInstanceOf(NullPointerException.class)
        .hasMessageContaining("must not be null");
  }

  @Test
  @DisplayName("constructor rejects null objectMapper")
  void constructor_nullObjectMapper_throwsNullPointerException() {
    assertThatThrownBy(() -> new IdempotencyFilter(store, null))
        .isInstanceOf(NullPointerException.class)
        .hasMessageContaining("must not be null");
  }

  @Nested
  @DisplayName("shouldNotFilter")
  class ShouldNotFilterTests {

    @Test
    @DisplayName("skips GET requests")
    void shouldNotFilter_getRequest_returnsTrue() {
      MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");
      assertThat(filter.shouldNotFilter(request)).isTrue();
    }

    @Test
    @DisplayName("skips DELETE requests")
    void shouldNotFilter_deleteRequest_returnsTrue() {
      MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/test/1");
      assertThat(filter.shouldNotFilter(request)).isTrue();
    }

    @Test
    @DisplayName("skips HEAD requests")
    void shouldNotFilter_headRequest_returnsTrue() {
      MockHttpServletRequest request = new MockHttpServletRequest("HEAD", "/api/test");
      assertThat(filter.shouldNotFilter(request)).isTrue();
    }

    @Test
    @DisplayName("skips OPTIONS requests")
    void shouldNotFilter_optionsRequest_returnsTrue() {
      MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/test");
      assertThat(filter.shouldNotFilter(request)).isTrue();
    }

    @Test
    @DisplayName("applies to POST requests")
    void shouldNotFilter_postRequest_returnsFalse() {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      assertThat(filter.shouldNotFilter(request)).isFalse();
    }

    @Test
    @DisplayName("applies to PUT requests")
    void shouldNotFilter_putRequest_returnsFalse() {
      MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/test");
      assertThat(filter.shouldNotFilter(request)).isFalse();
    }

    @Test
    @DisplayName("applies to PATCH requests")
    void shouldNotFilter_patchRequest_returnsFalse() {
      MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/test");
      assertThat(filter.shouldNotFilter(request)).isFalse();
    }
  }

  @Nested
  @DisplayName("doFilterInternal")
  class DoFilterTests {

    @Test
    @DisplayName("passes through when no idempotency key header")
    void doFilter_noHeader_passesThrough() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      // Filter chain was invoked (request passed through)
      assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    @DisplayName("passes through when idempotency key is blank")
    void doFilter_blankHeader_passesThrough() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, "   ");
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    @DisplayName("rejects key exceeding max length")
    void doFilter_keyTooLong_returns400() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, "x".repeat(129));
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_BAD_REQUEST);
      assertThat(chain.getRequest()).isNull(); // Chain not invoked
    }

    @Test
    @DisplayName("rejects key with special characters")
    void doFilter_keyWithSpecialChars_returns400() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, "key with spaces!");
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_BAD_REQUEST);
      assertThat(chain.getRequest()).isNull();
    }

    @Test
    @DisplayName("accepts UUID-style idempotency key")
    void doFilter_uuidKey_accepted() throws Exception {
      String key = "550e8400-e29b-41d4-a716-446655440000";
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key);
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      // Key was accepted (either stored or chain invoked)
      assertThat(response.getStatus()).isNotEqualTo(HttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    @DisplayName("returns cached response for duplicate key")
    void doFilter_duplicateKey_returnsCachedResponse() throws Exception {
      String key = "test-key-123";

      // First store a completed record
      IdempotencyRecord record = IdempotencyRecord.inProgress(key, "/api/test", "POST", "hash");
      store.tryStore(record);
      store.updateResponse(key, 201, "{\"id\":\"abc\"}", "hash");

      // Make a request with the same key
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key);
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      assertThat(response.getStatus()).isEqualTo(201);
      assertThat(response.getContentAsString()).isEqualTo("{\"id\":\"abc\"}");
      assertThat(chain.getRequest()).isNull(); // Chain not invoked
    }

    @Test
    @DisplayName("returns 422 when same key is reused with a different request body")
    void doFilter_sameKeyDifferentBody_returns422() throws Exception {
      String key = "reused-key-789";
      // Store a completed record with a known body hash
      String originalHash =
          "abc123def456abc123def456abc123def456abc123def456abc123def456abc1"; // 64-char hex
      IdempotencyRecord record =
          IdempotencyRecord.inProgress(key, "/api/test", "POST", originalHash);
      store.tryStore(record);
      store.updateResponse(key, 200, "{\"status\":\"ok\"}", originalHash);

      // Request with the same key but a DIFFERENT body (different hash will be computed)
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key);
      request.setContent("{\"different\":true}".getBytes(StandardCharsets.UTF_8));
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      assertThat(response.getStatus()).isEqualTo(422); // HTTP 422 Unprocessable Entity
      assertThat(chain.getRequest()).isNull(); // Chain must not be invoked
    }

    @Test
    @DisplayName("returns 409 for in-progress duplicate")
    void doFilter_inProgressDuplicate_returns409() throws Exception {
      String key = "in-progress-key";

      // Store an in-progress record (no response yet)
      IdempotencyRecord record = IdempotencyRecord.inProgress(key, "/api/test", "POST", "hash");
      store.tryStore(record);

      // Make a request with the same key
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key);
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_CONFLICT);
      assertThat(chain.getRequest()).isNull();
    }

    @Test
    @DisplayName("stores response after successful processing")
    void doFilter_firstRequest_storesResponse() throws Exception {
      String key = "new-key-456";

      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key);
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      // Verify the key was stored
      assertThat(store.find(key)).isPresent();
    }

    @Test
    @DisplayName("error response matches ErrorResponse JSON shape")
    void doFilter_keyTooLong_producesErrorResponseShape() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.addHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, "x".repeat(129));
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      String body = response.getContentAsString();
      assertThat(response.getContentType()).isEqualTo("application/json");
      assertThat(body).contains("\"timestamp\":");
      assertThat(body).contains("\"status\":400");
      assertThat(body).contains("\"error\":\"Bad Request\"");
      assertThat(body).contains("\"message\":");
      assertThat(body).contains("\"path\":\"/api/test\"");
      assertThat(body).contains("\"fieldErrors\":[]");
    }
  }

  @Nested
  @DisplayName("hashRequestBody")
  class HashTests {

    @Test
    @DisplayName("returns empty string for empty body")
    void hashRequestBody_emptyBody_returnsEmptyString() {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      ContentCachingRequestWrapper wrapper = new ContentCachingRequestWrapper(request);

      String hash = filter.hashRequestBody(wrapper);
      assertThat(hash).isEmpty();
    }

    @Test
    @DisplayName("returns consistent SHA-256 hash for same content")
    void hashRequestBody_sameContent_returnsSameHash() throws Exception {
      String body = "{\"name\":\"test\"}";

      MockHttpServletRequest request1 = new MockHttpServletRequest("POST", "/api/test");
      request1.setContent(body.getBytes(StandardCharsets.UTF_8));
      ContentCachingRequestWrapper wrapper1 = new ContentCachingRequestWrapper(request1);
      // Force the content to be cached by reading the input stream
      wrapper1.getInputStream().readAllBytes();

      MockHttpServletRequest request2 = new MockHttpServletRequest("POST", "/api/test");
      request2.setContent(body.getBytes(StandardCharsets.UTF_8));
      ContentCachingRequestWrapper wrapper2 = new ContentCachingRequestWrapper(request2);
      wrapper2.getInputStream().readAllBytes();

      String hash1 = filter.hashRequestBody(wrapper1);
      String hash2 = filter.hashRequestBody(wrapper2);

      assertThat(hash1).isNotEmpty().isEqualTo(hash2);
    }

    @Test
    @DisplayName("returns different hash for different content")
    void hashRequestBody_differentContent_returnsDifferentHash() throws Exception {
      MockHttpServletRequest request1 = new MockHttpServletRequest("POST", "/api/test");
      request1.setContent("{\"a\":1}".getBytes(StandardCharsets.UTF_8));
      ContentCachingRequestWrapper wrapper1 = new ContentCachingRequestWrapper(request1);
      wrapper1.getInputStream().readAllBytes();

      MockHttpServletRequest request2 = new MockHttpServletRequest("POST", "/api/test");
      request2.setContent("{\"a\":2}".getBytes(StandardCharsets.UTF_8));
      ContentCachingRequestWrapper wrapper2 = new ContentCachingRequestWrapper(request2);
      wrapper2.getInputStream().readAllBytes();

      String hash1 = filter.hashRequestBody(wrapper1);
      String hash2 = filter.hashRequestBody(wrapper2);

      assertThat(hash1).isNotEmpty();
      assertThat(hash2).isNotEmpty();
      assertThat(hash1).isNotEqualTo(hash2);
    }

    @Test
    @DisplayName("returns 64-character hex string (SHA-256)")
    void hashRequestBody_withContent_returns64CharHex() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");
      request.setContent("test body".getBytes(StandardCharsets.UTF_8));
      ContentCachingRequestWrapper wrapper = new ContentCachingRequestWrapper(request);
      wrapper.getInputStream().readAllBytes();

      String hash = filter.hashRequestBody(wrapper);

      assertThat(hash).hasSize(64).matches("^[0-9a-f]+$");
    }
  }
}

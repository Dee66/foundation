package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.web.util.ContentCachingRequestWrapper;

import com.acmebank.onboarding.application.port.out.IdempotencyStore;
import com.acmebank.onboarding.application.port.out.IdempotencyStore.IdempotencyRecord;
import com.acmebank.onboarding.infrastructure.adapter.mock.MockIdempotencyStoreAdapter;

import jakarta.servlet.http.HttpServletResponse;

@DisplayName("IdempotencyFilter")
class IdempotencyFilterTest {

    private MockIdempotencyStoreAdapter store;
    private IdempotencyFilter filter;

    @BeforeEach
    void setUp() {
        store = new MockIdempotencyStoreAdapter();
        filter = new IdempotencyFilter(store);
    }

    @Test
    @DisplayName("constructor rejects null store")
    void constructor_nullStore_throwsIllegalArgument() {
        assertThatThrownBy(() -> new IdempotencyFilter(null))
                .isInstanceOf(IllegalArgumentException.class)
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
        @DisplayName("returns cached response for duplicate key")
        void doFilter_duplicateKey_returnsCachedResponse() throws Exception {
            String key = "test-key-123";

            // First store a completed record
            IdempotencyRecord record = IdempotencyRecord.inProgress(key, "/api/test", "POST", "hash");
            store.tryStore(record);
            store.updateResponse(key, 201, "{\"id\":\"abc\"}");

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
    }
}

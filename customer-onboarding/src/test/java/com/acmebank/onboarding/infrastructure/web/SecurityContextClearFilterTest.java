package com.acmebank.onboarding.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.acmebank.onboarding.infrastructure.security.AuthenticationContext;
import com.acmebank.onboarding.infrastructure.security.SecurityContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@DisplayName("SecurityContextClearFilter")
class SecurityContextClearFilterTest {

  private final SecurityContextClearFilter filter = new SecurityContextClearFilter();

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clear();
  }

  @Nested
  @DisplayName("doFilterInternal")
  class DoFilterTests {

    @Test
    @DisplayName("clears SecurityContextHolder after successful request")
    void doFilter_afterSuccess_clearsContext() throws Exception {
      SecurityContextHolder.set(
          AuthenticationContext.authenticated("user-1", "User", java.util.Set.of("ADMIN")));

      MockHttpServletRequest request = new MockHttpServletRequest("GET", "/test");
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      // After filter completes, context must be reset to ANONYMOUS
      assertThat(SecurityContextHolder.get()).isSameAs(AuthenticationContext.ANONYMOUS);
    }

    @Test
    @DisplayName("clears SecurityContextHolder even when filter chain throws")
    void doFilter_afterException_clearsContext() {
      SecurityContextHolder.set(
          AuthenticationContext.authenticated("user-2", "User", java.util.Set.of()));

      MockHttpServletRequest request = new MockHttpServletRequest("POST", "/test");
      MockHttpServletResponse response = new MockHttpServletResponse();

      // Chain that throws a RuntimeException
      jakarta.servlet.FilterChain throwingChain =
          (req, res) -> {
            throw new RuntimeException("simulated downstream failure");
          };

      assertThatThrownBy(() -> filter.doFilterInternal(request, response, throwingChain))
          .isInstanceOf(RuntimeException.class)
          .hasMessage("simulated downstream failure");

      // Context must still be cleared after the exception
      assertThat(SecurityContextHolder.get()).isSameAs(AuthenticationContext.ANONYMOUS);
    }

    @Test
    @DisplayName("passes request through to the filter chain")
    void doFilter_passesRequestThrough() throws Exception {
      MockHttpServletRequest request = new MockHttpServletRequest("GET", "/test");
      MockHttpServletResponse response = new MockHttpServletResponse();
      MockFilterChain chain = new MockFilterChain();

      filter.doFilterInternal(request, response, chain);

      assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    @DisplayName("clears context that was set on the same virtual thread")
    void doFilter_virtualThread_clearsCorrectly() throws Exception {
      // Simulate context being set mid-request (as would happen after auth)
      MockHttpServletRequest request = new MockHttpServletRequest("GET", "/test");
      MockHttpServletResponse response = new MockHttpServletResponse();

      // Chain that sets context during processing
      jakarta.servlet.FilterChain setContextChain =
          (req, res) ->
              SecurityContextHolder.set(
                  AuthenticationContext.authenticated(
                      "mid-request-user", "User", java.util.Set.of()));

      filter.doFilterInternal(request, response, setContextChain);

      // Even though context was set inside the chain, it's cleared by the filter
      assertThat(SecurityContextHolder.get()).isSameAs(AuthenticationContext.ANONYMOUS);
    }
  }
}

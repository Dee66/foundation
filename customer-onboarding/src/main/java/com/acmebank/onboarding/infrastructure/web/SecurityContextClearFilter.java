package com.acmebank.onboarding.infrastructure.web;

import com.acmebank.onboarding.infrastructure.security.SecurityContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Clears the application {@link SecurityContextHolder} after every request completes.
 *
 * <p>Although virtual threads are not pooled in the same way as platform threads, the JVM may
 * reuse virtual thread instances across requests in future JDK releases. Even today, if code sets
 * the context outside the filter chain (e.g. in an async dispatch) and the clear is not called,
 * the ThreadLocal value leaks to the next request on the same thread. Running at
 * {@code LOWEST_PRECEDENCE} ensures this runs after all other filters, including error dispatch.
 *
 * <p>This filter mirrors the contract documented in {@link SecurityContextHolder}'s Javadoc:
 * callers must call {@code clear()} in a finally block.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class SecurityContextClearFilter extends OncePerRequestFilter {

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    try {
      filterChain.doFilter(request, response);
    } finally {
      SecurityContextHolder.clear();
    }
  }
}

package com.acmebank.onboarding.infrastructure.security;

import java.util.Objects;

/**
 * Thread-local holder for the current user's {@link AuthenticationContext}. Defaults to {@link
 * AuthenticationContext#ANONYMOUS}; will be replaced after ADR-005.
 *
 * <p><strong>Virtual thread note:</strong> ThreadLocal works correctly with virtual threads but
 * does not share across carrier threads. Migrate to {@code ScopedValue} (JEP 481) when stable.
 * Always call {@link #clear()} in a finally block.
 */
public final class SecurityContextHolder {

  private static final ThreadLocal<AuthenticationContext> CONTEXT =
      ThreadLocal.withInitial(() -> AuthenticationContext.ANONYMOUS);

  private SecurityContextHolder() {}

  /** Returns the current authentication context (never null). */
  public static AuthenticationContext get() {
    return CONTEXT.get();
  }

  /** Sets the authentication context for the current thread. Null resets to ANONYMOUS. */
  public static void set(AuthenticationContext context) {
    CONTEXT.set(Objects.requireNonNullElse(context, AuthenticationContext.ANONYMOUS));
  }

  /** Removes the authentication context. Must be called in a finally block. */
  public static void clear() {
    CONTEXT.remove();
  }
}

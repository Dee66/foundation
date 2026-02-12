package com.acmebank.onboarding.security;

/**
 * Thread-local holder for the current user's authentication context, decoupled from Spring
 * Security. Defaults to {@link AuthenticationContext#ANONYMOUS}; may be replaced after ADR-005.
 */
public final class SecurityContextHolder {

  private static final ThreadLocal<AuthenticationContext> CONTEXT =
      ThreadLocal.withInitial(() -> AuthenticationContext.ANONYMOUS);

  private SecurityContextHolder() {
    // Utility class
  }

  /**
   * Returns the current authentication context for the thread.
   *
   * @return current authentication context (never null, returns ANONYMOUS if unset)
   */
  public static AuthenticationContext get() {
    return CONTEXT.get();
  }

  /**
   * Sets the authentication context for the current thread.
   *
   * <p>Called by the authentication filter after validating the JWT or IDP token. Must be cleared
   * with {@link #clear()} in a finally block.
   *
   * @param context the authenticated user context
   */
  public static void set(AuthenticationContext context) {
    if (context == null) {
      CONTEXT.set(AuthenticationContext.ANONYMOUS);
    } else {
      CONTEXT.set(context);
    }
  }

  /**
   * Clears the authentication context for the current thread.
   *
   * <p>Must be called in the filter's finally block to prevent context leaking between requests
   * (especially with virtual threads/thread pools).
   */
  public static void clear() {
    CONTEXT.remove();
  }
}

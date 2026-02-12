package com.acmebank.onboarding.security;

/**
 * Thread-local holder for the current user's authentication context.
 *
 * <p>Similar to Spring Security's SecurityContextHolder but decoupled from
 * the Spring Security framework. When Spring Security is added (ADR-005),
 * this can be backed by SecurityContextHolder or replaced entirely.</p>
 *
 * <p>The authentication filter (to be built) sets the context at the start
 * of each request and clears it in a finally block. Application services
 * can then call {@link #get()} to access the current user without depending
 * on Spring Security directly.</p>
 *
 * <p>In dev mode, the context defaults to {@link AuthenticationContext#ANONYMOUS}.</p>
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
     * @return current authentication context (never null — returns ANONYMOUS if unset)
     */
    public static AuthenticationContext get() {
        return CONTEXT.get();
    }

    /**
     * Sets the authentication context for the current thread.
     *
     * <p>Called by the authentication filter after validating the JWT
     * or IDP token. Must be cleared with {@link #clear()} in a finally block.</p>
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
     * <p>Must be called in the filter's finally block to prevent context
     * leaking between requests (especially with virtual threads/thread pools).</p>
     */
    public static void clear() {
        CONTEXT.remove();
    }
}

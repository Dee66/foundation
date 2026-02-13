/**
 * Security primitives: authentication context and thread-local security holder.
 *
 * <p>Provides {@link com.capitec.onboarding.infrastructure.security.AuthenticationContext} (an
 * immutable record carrying the authenticated principal) and {@link
 * com.capitec.onboarding.infrastructure.security.SecurityContextHolder} for propagating identity
 * through the request lifecycle. Uses {@link ThreadLocal}; migrate to {@code ScopedValue} (JEP 481)
 * when stable.
 */
package com.capitec.onboarding.infrastructure.security;

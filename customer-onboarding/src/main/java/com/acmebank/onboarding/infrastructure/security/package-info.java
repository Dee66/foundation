/**
 * Authentication context and thread-local holder. Uses {@link ThreadLocal}; migrate to {@code
 * ScopedValue} (JEP 481) when stable.
 */
package com.acmebank.onboarding.infrastructure.security;

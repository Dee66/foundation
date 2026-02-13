package com.acmebank.onboarding.infrastructure.security;

import java.time.Instant;
import java.util.Set;

/**
 * Immutable authentication context decoupled from Spring Security. Populated from JWT/IDP tokens
 * after ADR-005; until then, {@link SecurityContextHolder} provides {@link #ANONYMOUS}.
 *
 * @param userId unique user identifier (from IDP or JWT sub claim)
 * @param displayName human-readable name (for logging, NOT for authz decisions)
 * @param roles role names for authorization checks
 * @param permissions fine-grained permissions (e.g., "document:upload")
 * @param authenticatedAt when the user was authenticated
 */
public record AuthenticationContext(
    String userId,
    String displayName,
    Set<String> roles,
    Set<String> permissions,
    Instant authenticatedAt) {

  /** Defensive copy: ensures immutability even when constructed directly. */
  public AuthenticationContext {
    roles = roles != null ? Set.copyOf(roles) : Set.of();
    permissions = permissions != null ? Set.copyOf(permissions) : Set.of();
  }

  /** Anonymous/unauthenticated context for development mode. */
  public static final AuthenticationContext ANONYMOUS =
      new AuthenticationContext("anonymous", "Anonymous User", Set.of(), Set.of(), Instant.EPOCH);

  /** Creates a context with roles only. */
  public static AuthenticationContext authenticated(
      String userId, String displayName, Set<String> roles) {
    return new AuthenticationContext(userId, displayName, roles, Set.of(), Instant.now());
  }

  /** Creates a context with roles and fine-grained permissions. */
  public static AuthenticationContext fullyAuthenticated(
      String userId, String displayName, Set<String> roles, Set<String> permissions) {
    return new AuthenticationContext(userId, displayName, roles, permissions, Instant.now());
  }

  /** Checks if the user has the given role. */
  public boolean hasRole(String role) {
    return roles.contains(role);
  }

  /** Checks if the user has the given permission. */
  public boolean hasPermission(String permission) {
    return permissions.contains(permission);
  }

  /** Returns true if this is not the anonymous context. */
  public boolean isAuthenticated() {
    return !"anonymous".equals(userId);
  }
}

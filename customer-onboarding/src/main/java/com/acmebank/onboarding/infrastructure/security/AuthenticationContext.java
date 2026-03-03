package com.acmebank.onboarding.infrastructure.security;

import java.time.Instant;
import java.util.Set;

/**
 * Authentication context passed through the request lifecycle. Token-populated after ADR-005; until
 * then, {@link SecurityContextHolder} provides {@link #ANONYMOUS}.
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

  public boolean hasRole(String role) {
    return roles.contains(role);
  }

  public boolean hasPermission(String permission) {
    return permissions.contains(permission);
  }

  /**
   * Returns {@code true} if this context represents an authenticated user.
   *
   * <p>Uses reference equality against the {@link #ANONYMOUS} constant — safe because {@code
   * ANONYMOUS} is the single shared constant instance and records are value-based. This avoids a
   * magic-string comparison that could silently drift from {@code ANONYMOUS.userId}.
   */
  public boolean isAuthenticated() {
    return this != ANONYMOUS;
  }
}

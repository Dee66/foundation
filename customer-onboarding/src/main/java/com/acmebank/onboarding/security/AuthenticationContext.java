package com.acmebank.onboarding.security;

import java.time.Instant;
import java.util.Set;

/**
 * Immutable representation of the authenticated user context.
 *
 * <p>Decoupled from Spring Security or any specific auth provider.
 * When authentication is implemented (ADR-005), this record will be
 * populated from the JWT claims or IDP token by the security filter.</p>
 *
 * <p>Until then, the {@link SecurityContextHolder} provides a default
 * "anonymous" context for development.</p>
 *
 * @param userId       unique user identifier (from IDP or JWT sub claim)
 * @param displayName  human-readable name (for logging, NOT for authz decisions)
 * @param roles        set of role names for authorization checks
 * @param permissions  fine-grained permissions (e.g., "document:upload")
 * @param authenticatedAt when the user was authenticated
 */
public record AuthenticationContext(
        String userId,
        String displayName,
        Set<String> roles,
        Set<String> permissions,
        Instant authenticatedAt
) {

    /** Anonymous/unauthenticated context for development mode. */
    public static final AuthenticationContext ANONYMOUS = new AuthenticationContext(
            "anonymous",
            "Anonymous User",
            Set.of(),
            Set.of(),
            Instant.EPOCH
    );

    /**
     * Creates a context for an authenticated user.
     *
     * @param userId      unique user identifier
     * @param displayName human-readable name
     * @param roles       authorization roles
     * @return authentication context
     */
    public static AuthenticationContext authenticated(String userId, String displayName, Set<String> roles) {
        return new AuthenticationContext(
                userId,
                displayName,
                Set.copyOf(roles),
                Set.of(),
                Instant.now()
        );
    }

    /**
     * Creates a context with both roles and permissions.
     *
     * @param userId      unique user identifier
     * @param displayName human-readable name
     * @param roles       authorization roles
     * @param permissions fine-grained permissions
     * @return authentication context
     */
    public static AuthenticationContext fullyAuthenticated(String userId, String displayName,
                                                           Set<String> roles, Set<String> permissions) {
        return new AuthenticationContext(
                userId,
                displayName,
                Set.copyOf(roles),
                Set.copyOf(permissions),
                Instant.now()
        );
    }

    /**
     * Checks if the user has a specific role.
     *
     * @param role the role to check
     * @return true if the user has the role
     */
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    /**
     * Checks if the user has a specific permission.
     *
     * @param permission the permission to check
     * @return true if the user has the permission
     */
    public boolean hasPermission(String permission) {
        return permissions != null && permissions.contains(permission);
    }

    /**
     * Returns whether this represents an authenticated user (not anonymous).
     *
     * @return true if authenticated
     */
    public boolean isAuthenticated() {
        return !"anonymous".equals(userId);
    }
}

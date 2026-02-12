package com.acmebank.onboarding.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("AuthenticationContext")
class AuthenticationContextTest {

    @Nested
    @DisplayName("ANONYMOUS constant")
    class AnonymousTests {

        @Test
        @DisplayName("has 'anonymous' userId")
        void anonymous_userId_isAnonymous() {
            assertThat(AuthenticationContext.ANONYMOUS.userId()).isEqualTo("anonymous");
        }

        @Test
        @DisplayName("has empty roles")
        void anonymous_roles_isEmpty() {
            assertThat(AuthenticationContext.ANONYMOUS.roles()).isEmpty();
        }

        @Test
        @DisplayName("has empty permissions")
        void anonymous_permissions_isEmpty() {
            assertThat(AuthenticationContext.ANONYMOUS.permissions()).isEmpty();
        }

        @Test
        @DisplayName("isAuthenticated returns false")
        void anonymous_isAuthenticated_returnsFalse() {
            assertThat(AuthenticationContext.ANONYMOUS.isAuthenticated()).isFalse();
        }
    }

    @Nested
    @DisplayName("authenticated factory")
    class AuthenticatedTests {

        @Test
        @DisplayName("creates context with userId, displayName, and roles")
        void authenticated_withRoles_createsContext() {
            AuthenticationContext ctx = AuthenticationContext.authenticated(
                    "user-123", "John Doe", Set.of("ADMIN", "USER"));

            assertThat(ctx.userId()).isEqualTo("user-123");
            assertThat(ctx.displayName()).isEqualTo("John Doe");
            assertThat(ctx.roles()).containsExactlyInAnyOrder("ADMIN", "USER");
            assertThat(ctx.permissions()).isEmpty();
            assertThat(ctx.authenticatedAt()).isNotNull();
        }

        @Test
        @DisplayName("isAuthenticated returns true")
        void authenticated_isAuthenticated_returnsTrue() {
            AuthenticationContext ctx = AuthenticationContext.authenticated(
                    "user-123", "John", Set.of());
            assertThat(ctx.isAuthenticated()).isTrue();
        }

        @Test
        @DisplayName("roles are immutable")
        void authenticated_roles_areImmutable() {
            Set<String> mutableRoles = new java.util.HashSet<>(Set.of("ADMIN"));
            AuthenticationContext ctx = AuthenticationContext.authenticated("user-1", "User", mutableRoles);

            // Modifying the original set should not affect the context
            mutableRoles.add("SUPER_ADMIN");
            assertThat(ctx.roles()).doesNotContain("SUPER_ADMIN");
        }
    }

    @Nested
    @DisplayName("fullyAuthenticated factory")
    class FullyAuthenticatedTests {

        @Test
        @DisplayName("creates context with roles and permissions")
        void fullyAuthenticated_withPermissions_createsContext() {
            AuthenticationContext ctx = AuthenticationContext.fullyAuthenticated(
                    "user-456", "Jane", Set.of("USER"), Set.of("document:upload", "document:read"));

            assertThat(ctx.roles()).containsExactly("USER");
            assertThat(ctx.permissions()).containsExactlyInAnyOrder("document:upload", "document:read");
        }
    }

    @Nested
    @DisplayName("hasRole")
    class HasRoleTests {

        @Test
        @DisplayName("returns true for existing role")
        void hasRole_existingRole_returnsTrue() {
            AuthenticationContext ctx = AuthenticationContext.authenticated(
                    "user-1", "User", Set.of("ADMIN"));
            assertThat(ctx.hasRole("ADMIN")).isTrue();
        }

        @Test
        @DisplayName("returns false for missing role")
        void hasRole_missingRole_returnsFalse() {
            AuthenticationContext ctx = AuthenticationContext.authenticated(
                    "user-1", "User", Set.of("USER"));
            assertThat(ctx.hasRole("ADMIN")).isFalse();
        }
    }

    @Nested
    @DisplayName("hasPermission")
    class HasPermissionTests {

        @Test
        @DisplayName("returns true for existing permission")
        void hasPermission_existingPermission_returnsTrue() {
            AuthenticationContext ctx = AuthenticationContext.fullyAuthenticated(
                    "user-1", "User", Set.of(), Set.of("document:upload"));
            assertThat(ctx.hasPermission("document:upload")).isTrue();
        }

        @Test
        @DisplayName("returns false for missing permission")
        void hasPermission_missingPermission_returnsFalse() {
            AuthenticationContext ctx = AuthenticationContext.fullyAuthenticated(
                    "user-1", "User", Set.of(), Set.of("document:read"));
            assertThat(ctx.hasPermission("document:upload")).isFalse();
        }
    }

    @Nested
    @DisplayName("record semantics")
    class RecordSemanticsTests {

        @Test
        @DisplayName("equals for same content")
        void equals_sameContent_areEqual() {
            Instant now = Instant.now();
            Set<String> roles = Set.of("USER");
            Set<String> perms = Set.of();

            AuthenticationContext ctx1 = new AuthenticationContext("u1", "User", roles, perms, now);
            AuthenticationContext ctx2 = new AuthenticationContext("u1", "User", roles, perms, now);

            assertThat(ctx1).isEqualTo(ctx2);
        }
    }
}

package com.acmebank.onboarding.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("SecurityContextHolder")
class SecurityContextHolderTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clear();
    }

    @Nested
    @DisplayName("get")
    class GetTests {

        @Test
        @DisplayName("returns ANONYMOUS by default")
        void get_default_returnsAnonymous() {
            AuthenticationContext ctx = SecurityContextHolder.get();
            assertThat(ctx).isEqualTo(AuthenticationContext.ANONYMOUS);
            assertThat(ctx.isAuthenticated()).isFalse();
        }

        @Test
        @DisplayName("returns set context after set()")
        void get_afterSet_returnsSetContext() {
            AuthenticationContext expected = AuthenticationContext.authenticated(
                    "user-1", "User", Set.of("ADMIN"));
            SecurityContextHolder.set(expected);

            AuthenticationContext actual = SecurityContextHolder.get();
            assertThat(actual).isEqualTo(expected);
            assertThat(actual.isAuthenticated()).isTrue();
        }
    }

    @Nested
    @DisplayName("set")
    class SetTests {

        @Test
        @DisplayName("sets authentication context")
        void set_validContext_storesIt() {
            AuthenticationContext ctx = AuthenticationContext.authenticated(
                    "user-2", "Jane", Set.of("USER"));
            SecurityContextHolder.set(ctx);

            assertThat(SecurityContextHolder.get()).isEqualTo(ctx);
        }

        @Test
        @DisplayName("null context reverts to ANONYMOUS")
        void set_nullContext_revertsToAnonymous() {
            SecurityContextHolder.set(AuthenticationContext.authenticated(
                    "user-1", "User", Set.of()));
            SecurityContextHolder.set(null);

            assertThat(SecurityContextHolder.get()).isEqualTo(AuthenticationContext.ANONYMOUS);
        }
    }

    @Nested
    @DisplayName("clear")
    class ClearTests {

        @Test
        @DisplayName("clears context back to ANONYMOUS")
        void clear_afterSet_revertsToAnonymous() {
            SecurityContextHolder.set(AuthenticationContext.authenticated(
                    "user-1", "User", Set.of()));
            SecurityContextHolder.clear();

            assertThat(SecurityContextHolder.get()).isEqualTo(AuthenticationContext.ANONYMOUS);
        }

        @Test
        @DisplayName("multiple clears are safe")
        void clear_multipleTimes_isSafe() {
            SecurityContextHolder.clear();
            SecurityContextHolder.clear();

            assertThat(SecurityContextHolder.get()).isEqualTo(AuthenticationContext.ANONYMOUS);
        }
    }

    @Nested
    @DisplayName("thread isolation")
    class ThreadIsolationTests {

        @Test
        @DisplayName("context is isolated per thread")
        void threadIsolation_differentThreads_independentContexts() throws InterruptedException {
            AuthenticationContext mainContext = AuthenticationContext.authenticated(
                    "main-user", "Main", Set.of("ADMIN"));
            SecurityContextHolder.set(mainContext);

            AuthenticationContext[] otherThreadContext = new AuthenticationContext[1];
            Thread otherThread = new Thread(() -> otherThreadContext[0] = SecurityContextHolder.get());
            otherThread.start();
            otherThread.join();

            // Main thread should still have its context
            assertThat(SecurityContextHolder.get()).isEqualTo(mainContext);
            // Other thread should have ANONYMOUS (not main thread's context)
            assertThat(otherThreadContext[0]).isEqualTo(AuthenticationContext.ANONYMOUS);
        }
    }
}

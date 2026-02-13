package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.acmebank.onboarding.infrastructure.security.AuthenticationContext;
import com.acmebank.onboarding.infrastructure.security.SecurityContextHolder;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.AuditorAware;

@DisplayName("JpaAuditingConfig")
class JpaAuditingConfigTest {

  private final JpaAuditingConfig config = new JpaAuditingConfig();

  @AfterEach
  void cleanup() {
    SecurityContextHolder.clear();
  }

  @Test
  @DisplayName("auditorProvider returns 'anonymous' when no user authenticated")
  void auditorProvider_returnsAnonymous_whenNoAuth() {
    AuditorAware<String> auditor = config.auditorProvider();

    Optional<String> currentAuditor = auditor.getCurrentAuditor();

    assertThat(currentAuditor).isPresent().contains("anonymous");
  }

  @Test
  @DisplayName("auditorProvider returns authenticated userId")
  void auditorProvider_returnsUserId_whenAuthenticated() {
    SecurityContextHolder.set(
        AuthenticationContext.authenticated("user-42", "Test User", Set.of("ROLE_USER")));

    AuditorAware<String> auditor = config.auditorProvider();

    assertThat(auditor.getCurrentAuditor()).isPresent().contains("user-42");
  }

  @Test
  @DisplayName("auditorProvider never returns empty")
  void auditorProvider_neverEmpty() {
    AuditorAware<String> auditor = config.auditorProvider();

    assertThat(auditor.getCurrentAuditor()).isNotEmpty();
  }
}

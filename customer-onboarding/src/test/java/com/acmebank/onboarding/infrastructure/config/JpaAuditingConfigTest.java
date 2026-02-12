package com.acmebank.onboarding.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.AuditorAware;

@DisplayName("JpaAuditingConfig")
class JpaAuditingConfigTest {

    private final JpaAuditingConfig config = new JpaAuditingConfig();

    @Test
    @DisplayName("auditorProvider returns 'system' as current auditor")
    void auditorProvider_returnsSystem() {
        AuditorAware<String> auditor = config.auditorProvider();

        Optional<String> currentAuditor = auditor.getCurrentAuditor();

        assertThat(currentAuditor).isPresent().contains("system");
    }

    @Test
    @DisplayName("auditorProvider never returns empty")
    void auditorProvider_neverEmpty() {
        AuditorAware<String> auditor = config.auditorProvider();

        assertThat(auditor.getCurrentAuditor()).isNotEmpty();
    }
}

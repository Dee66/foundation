package com.acmebank.onboarding.infrastructure.config;

import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables JPA auditing for @CreatedDate, @LastModifiedDate, @CreatedBy, @LastModifiedBy.
 *
 * Currently returns "system" as auditor. After ADR-005, replace with
 * SecurityContext-based resolution for the actual authenticated user.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {

    @Bean
    AuditorAware<String> auditorProvider() {
        // Return "system" until authentication is implemented (ADR-005)
        return () -> Optional.of("system");
    }
}

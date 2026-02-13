package com.acmebank.onboarding.infrastructure.config;

import com.acmebank.onboarding.infrastructure.security.SecurityContextHolder;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables JPA auditing for @CreatedDate, @LastModifiedDate, @CreatedBy, @LastModifiedBy.
 *
 * <p>Resolves the current user from {@link SecurityContextHolder}. Returns "anonymous" until
 * authentication is wired (ADR-005).
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {

  @Bean
  AuditorAware<String> auditorProvider() {
    return () -> Optional.of(SecurityContextHolder.get().userId());
  }
}

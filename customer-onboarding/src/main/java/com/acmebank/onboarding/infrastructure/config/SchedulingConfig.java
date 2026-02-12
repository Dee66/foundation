package com.acmebank.onboarding.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables Spring's scheduled task execution.
 *
 * <p>Required for {@code @Scheduled} annotations to work, used by:</p>
 * <ul>
 *   <li>{@code OutboxPoller} — polls for unpublished outbox events</li>
 *   <li>{@code OutboxCleanupJob} — removes old published events</li>
 * </ul>
 *
 * <p>Uses virtual threads for scheduled tasks when available (Java 21+, Spring Boot 3.2+).</p>
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
    // Intentionally empty — @EnableScheduling activates the scheduler
}

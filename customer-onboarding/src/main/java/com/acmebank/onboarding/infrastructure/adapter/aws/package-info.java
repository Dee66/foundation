/**
 * AWS adapter implementations for outbound ports.
 *
 * <p>Real AWS SDK integrations, conditionally activated via {@code @ConditionalOnProperty}. All
 * adapters target the {@code af-south-1} (Cape Town) region for POPIA data residency compliance.
 * Local development uses LocalStack via the {@code dev} profile.
 */
package com.acmebank.onboarding.infrastructure.adapter.aws;

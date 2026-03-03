/**
 * Logging infrastructure: structured audit events and PII-safe log masking.
 *
 * <p>Provides {@link com.acmebank.onboarding.infrastructure.logging.AuditLogger} for immutable
 * audit trail records and {@link
 * com.acmebank.onboarding.infrastructure.logging.PiiMaskingConverter} to redact sensitive data (ID
 * numbers, phone numbers, emails) before log output.
 */
package com.acmebank.onboarding.infrastructure.logging;

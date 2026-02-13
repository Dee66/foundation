/**
 * Logging infrastructure: structured audit events and PII-safe log masking.
 *
 * <p>Provides {@link com.capitec.onboarding.infrastructure.logging.AuditLogger} for immutable audit
 * trail records and {@link com.capitec.onboarding.infrastructure.logging.PiiMaskingConverter} to
 * redact sensitive data (ID numbers, phone numbers, emails) before log output.
 */
package com.capitec.onboarding.infrastructure.logging;

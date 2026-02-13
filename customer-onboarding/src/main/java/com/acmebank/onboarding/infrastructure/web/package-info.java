/**
 * Web layer: HTTP filters, API response wrappers, and request/response contracts.
 *
 * <p>Contains servlet filters (correlation ID propagation, idempotency, request logging, metrics),
 * standardised response envelopes ({@link com.acmebank.onboarding.infrastructure.web.ApiResponse},
 * {@link com.acmebank.onboarding.infrastructure.web.PagedResponse}), and the {@link
 * com.acmebank.onboarding.infrastructure.web.ErrorResponse} contract returned on all error paths.
 */
package com.acmebank.onboarding.infrastructure.web;

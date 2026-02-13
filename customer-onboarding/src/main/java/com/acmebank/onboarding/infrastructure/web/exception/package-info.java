/**
 * Global exception handling: maps exceptions to standardised {@code ErrorResponse} payloads.
 *
 * <p>{@link com.acmebank.onboarding.infrastructure.web.exception.ApiExceptionHandler} translates
 * domain, validation, security, and framework exceptions into appropriate HTTP status codes with
 * correlation IDs. Stack traces are never exposed to clients.
 */
package com.acmebank.onboarding.infrastructure.web.exception;

/**
 * Domain exception hierarchy.
 *
 * <p>{@link com.acmebank.onboarding.domain.exception.DomainException} is the base for all
 * business-rule violations. Subtypes like {@link
 * com.acmebank.onboarding.domain.exception.EntityNotFoundException} carry semantic meaning that the
 * web layer maps to appropriate HTTP status codes.
 */
package com.acmebank.onboarding.domain.exception;

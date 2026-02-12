package com.acmebank.onboarding.domain.exception;

/**
 * Thrown when a business rule or domain invariant is violated.
 * The specific rule name identifies what constraint was broken.
 */
public class BusinessRuleViolationException extends DomainException {

    private final String ruleName;

    public BusinessRuleViolationException(String ruleName, String message) {
        super("BUSINESS_RULE_VIOLATION", message);
        this.ruleName = ruleName;
    }

    public String getRuleName() {
        return ruleName;
    }
}

package com.acmebank.onboarding.domain.exception;

/**
 * Thrown when an external integration service is unavailable or times out.
 */
public class IntegrationException extends DomainException {

    private final String serviceName;
    private final boolean retryable;

    public IntegrationException(String serviceName, String message, boolean retryable) {
        super("INTEGRATION_ERROR", serviceName + ": " + message);
        this.serviceName = serviceName;
        this.retryable = retryable;
    }

    public IntegrationException(String serviceName, String message, boolean retryable,
                                Throwable cause) {
        super("INTEGRATION_ERROR", serviceName + ": " + message, cause);
        this.serviceName = serviceName;
        this.retryable = retryable;
    }

    public String getServiceName() {
        return serviceName;
    }

    /**
     * Whether the caller should retry this operation.
     *
     * @return true if the failure is transient (timeout, 503), false if permanent (404, 400)
     */
    public boolean isRetryable() {
        return retryable;
    }
}

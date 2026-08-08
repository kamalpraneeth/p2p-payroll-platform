package com.p2p.invoice.exception;

/**
 * Thrown when a downstream service call (e.g. procurement-service) fails.
 *
 * Interview note: this is the right place to add circuit-breaker logic
 * (Resilience4j) or fallback behavior in a production system. For now it
 * surfaces a 503 so the caller knows the failure is external, not their fault.
 */
public class ExternalServiceException extends RuntimeException {

    public ExternalServiceException(String message) {
        super(message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}

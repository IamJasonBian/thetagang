package com.thetagang.ibkr.exception;

/**
 * Raised when an IBKR request does not complete within the configured timeout.
 * Mirrors {@code thetagang.ibkr.IBKRRequestTimeout}.
 */
public class IbkrRequestTimeoutException extends RuntimeException {

    public IbkrRequestTimeoutException(String description, int timeoutSeconds) {
        super("Timed out waiting for " + description + " after " + timeoutSeconds + " seconds");
    }
}

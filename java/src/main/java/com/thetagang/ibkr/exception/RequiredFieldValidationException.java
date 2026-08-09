package com.thetagang.ibkr.exception;

/**
 * Raised when one or more required market-data fields fail to arrive for a contract.
 * Mirrors {@code thetagang.ibkr.RequiredFieldValidationError}.
 */
public class RequiredFieldValidationException extends RuntimeException {

    public RequiredFieldValidationException(String message) {
        super(message);
    }
}

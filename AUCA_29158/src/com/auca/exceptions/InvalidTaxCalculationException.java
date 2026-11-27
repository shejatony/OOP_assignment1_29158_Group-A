package com.auca.exceptions;

/** Thrown when a declared or calculated amount does not match the expected calculation. */
public class InvalidTaxCalculationException extends ValidationException {
    public InvalidTaxCalculationException(String message) {
        super(message);
    }
}

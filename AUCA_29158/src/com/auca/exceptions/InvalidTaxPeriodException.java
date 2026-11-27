package com.auca.exceptions;

/** Thrown when a tax period or due date is impossible (start after end, due date before period end, ...). */
public class InvalidTaxPeriodException extends ValidationException {
    public InvalidTaxPeriodException(String message) {
        super(message);
    }
}

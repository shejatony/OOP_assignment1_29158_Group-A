package com.auca.exceptions;

/** Thrown when a record is asked to move to a status that is not allowed from its current status. */
public class InvalidStatusTransitionException extends ValidationException {
    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}

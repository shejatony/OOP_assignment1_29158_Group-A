package com.auca.exceptions;

/** Thrown when a field or a whole record breaks a validation rule. Parent of the more specific validation errors. */
public class ValidationException extends Exception {
    public ValidationException(String message) {
        super(message);
    }
}

package com.auca.exceptions;

/** Thrown when an operation needs another record or condition that does not exist yet. */
public class PrerequisiteMissingException extends Exception {
    public PrerequisiteMissingException(String message) {
        super(message);
    }
}

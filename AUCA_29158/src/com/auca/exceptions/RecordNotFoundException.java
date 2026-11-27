package com.auca.exceptions;

/** Thrown when an ID, TIN or code does not match any saved record. */
public class RecordNotFoundException extends Exception {
    public RecordNotFoundException(String message) {
        super(message);
    }
}

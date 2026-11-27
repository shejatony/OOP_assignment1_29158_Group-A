package com.auca.exceptions;

/** Thrown when a unique value (ID, TIN, national ID, payment reference, ...) already exists. */
public class DuplicateRecordException extends Exception {
    public DuplicateRecordException(String message) {
        super(message);
    }
}

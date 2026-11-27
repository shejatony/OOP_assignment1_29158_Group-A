package com.auca.exceptions;

/** Thrown when an officer is inactive or above their approval limit. */
public class UnauthorizedApprovalException extends Exception {
    public UnauthorizedApprovalException(String message) {
        super(message);
    }
}

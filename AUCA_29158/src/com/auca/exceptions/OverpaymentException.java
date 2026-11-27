package com.auca.exceptions;

/** Thrown when a payment or refund amount is larger than what is allowed (outstanding balance / overpayment). */
public class OverpaymentException extends Exception {
    public OverpaymentException(String message) {
        super(message);
    }
}

package com.paymentsim.iso8583;

/**
 * Thrown when a raw wire message cannot be parsed into an {@link ISO8583Message}.
 */
public class ISO8583ParseException extends RuntimeException {

    public ISO8583ParseException(String message) {
        super(message);
    }

    public ISO8583ParseException(String message, Throwable cause) {
        super(message, cause);
    }
}

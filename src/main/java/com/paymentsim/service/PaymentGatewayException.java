package com.paymentsim.service;

/**
 * Thrown when the payment gateway encounters an unexpected system-level failure
 * (as opposed to a normal business decline, which is returned as a
 * {@code TransactionResult} rather than thrown).
 */
public class PaymentGatewayException extends RuntimeException {

    public PaymentGatewayException(String message) {
        super(message);
    }

    public PaymentGatewayException(String message, Throwable cause) {
        super(message, cause);
    }
}

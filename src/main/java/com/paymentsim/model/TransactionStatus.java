package com.paymentsim.model;

/**
 * Possible outcomes of a simulated payment authorization.
 */
public enum TransactionStatus {
    APPROVED,
    DECLINED_INVALID_CARD,
    DECLINED_INSUFFICIENT_FUNDS,
    DECLINED_EXPIRED_CARD,
    DECLINED_INVALID_AMOUNT,
    DECLINED_UNSUPPORTED_CURRENCY,
    DECLINED_LIMIT_EXCEEDED,
    FAILED_SYSTEM_ERROR
}

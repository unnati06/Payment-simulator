package com.paymentsim.model;

import java.time.Instant;

/**
 * Outcome of processing a {@link TransactionRequest}.
 */
public final class TransactionResult {

    private final TransactionStatus status;
    private final String authorizationCode;
    private final String stan;
    private final Instant processedAt;
    private final String responseMessage;

    private TransactionResult(TransactionStatus status, String authorizationCode,
                               String stan, Instant processedAt, String responseMessage) {
        this.status = status;
        this.authorizationCode = authorizationCode;
        this.stan = stan;
        this.processedAt = processedAt;
        this.responseMessage = responseMessage;
    }

    public static TransactionResult approved(String authorizationCode, String stan) {
        return new TransactionResult(TransactionStatus.APPROVED, authorizationCode, stan,
                Instant.now(), "Transaction approved");
    }

    public static TransactionResult declined(TransactionStatus status, String stan, String reason) {
        if (status == TransactionStatus.APPROVED) {
            throw new IllegalArgumentException("Use approved() for APPROVED status");
        }
        return new TransactionResult(status, null, stan, Instant.now(), reason);
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public String getAuthorizationCode() {
        return authorizationCode;
    }

    public String getStan() {
        return stan;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public String getResponseMessage() {
        return responseMessage;
    }

    public boolean isApproved() {
        return status == TransactionStatus.APPROVED;
    }
}

package com.paymentsim.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Represents an incoming request to authorize a payment.
 */
public final class TransactionRequest {

    private final String merchantId;
    private final Card card;
    private final BigDecimal amount;
    private final String currencyCode; // ISO 4217, e.g. "INR", "USD"
    private final String stan; // System Trace Audit Number, mirrors ISO 8583 field 11

    public TransactionRequest(String merchantId, Card card, BigDecimal amount,
                               String currencyCode, String stan) {
        this.merchantId = merchantId;
        this.card = card;
        this.amount = amount;
        this.currencyCode = currencyCode;
        this.stan = stan;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public Card getCard() {
        return card;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public String getStan() {
        return stan;
    }

    /** True if the card's expiry date is before the given reference month. */
    public boolean isCardExpiredAsOf(YearMonth reference) {
        try {
            int month = Integer.parseInt(card.getExpiryMonth());
            int year = 2000 + Integer.parseInt(card.getExpiryYear());
            YearMonth expiry = YearMonth.of(year, month);
            return expiry.isBefore(reference);
        } catch (NumberFormatException e) {
            // Unparseable expiry is treated as expired/invalid.
            return true;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TransactionRequest)) return false;
        TransactionRequest that = (TransactionRequest) o;
        return Objects.equals(merchantId, that.merchantId)
                && Objects.equals(card, that.card)
                && Objects.equals(amount, that.amount)
                && Objects.equals(currencyCode, that.currencyCode)
                && Objects.equals(stan, that.stan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(merchantId, card, amount, currencyCode, stan);
    }
}

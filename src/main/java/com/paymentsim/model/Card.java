package com.paymentsim.model;

import java.util.Objects;

/**
 * Represents a payment card used in a transaction request.
 */
public final class Card {

    private final String pan; // Primary Account Number
    private final String expiryMonth;
    private final String expiryYear;
    private final String cvv;

    public Card(String pan, String expiryMonth, String expiryYear, String cvv) {
        this.pan = pan;
        this.expiryMonth = expiryMonth;
        this.expiryYear = expiryYear;
        this.cvv = cvv;
    }

    public String getPan() {
        return pan;
    }

    public String getExpiryMonth() {
        return expiryMonth;
    }

    public String getExpiryYear() {
        return expiryYear;
    }

    public String getCvv() {
        return cvv;
    }

    /** Returns the PAN with all but the last 4 digits masked, e.g. ************1881 */
    public String maskedPan() {
        if (pan == null || pan.length() < 4) {
            return "****";
        }
        String lastFour = pan.substring(pan.length() - 4);
        return "*".repeat(pan.length() - 4) + lastFour;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Card)) return false;
        Card card = (Card) o;
        return Objects.equals(pan, card.pan)
                && Objects.equals(expiryMonth, card.expiryMonth)
                && Objects.equals(expiryYear, card.expiryYear)
                && Objects.equals(cvv, card.cvv);
    }

    @Override
    public int hashCode() {
        return Objects.hash(pan, expiryMonth, expiryYear, cvv);
    }

    @Override
    public String toString() {
        return "Card{pan=" + maskedPan() + ", exp=" + expiryMonth + "/" + expiryYear + "}";
    }
}

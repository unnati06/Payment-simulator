package com.paymentsim.validation;

import com.paymentsim.model.Card;

/**
 * Validates card details using the Luhn checksum algorithm (ISO/IEC 7812-1)
 * and basic structural rules. This mirrors first-line validation performed
 * before a card is sent for authorization in a real payment gateway.
 */
public final class CardValidator {

    /**
     * Validates a PAN using the Luhn algorithm.
     *
     * @param pan the primary account number as a digit string
     * @return true if the PAN passes the Luhn checksum and length checks
     */
    public boolean isValidPan(String pan) {
        if (pan == null || !pan.matches("\\d{12,19}")) {
            return false;
        }
        return passesLuhnCheck(pan);
    }

    public boolean isValidCard(Card card) {
        if (card == null) {
            return false;
        }
        return isValidPan(card.getPan())
                && isValidExpiry(card.getExpiryMonth(), card.getExpiryYear())
                && isValidCvv(card.getCvv());
    }

    public boolean isValidExpiry(String month, String year) {
        if (month == null || year == null) {
            return false;
        }
        if (!month.matches("\\d{2}") || !year.matches("\\d{2}")) {
            return false;
        }
        int m = Integer.parseInt(month);
        return m >= 1 && m <= 12;
    }

    public boolean isValidCvv(String cvv) {
        return cvv != null && cvv.matches("\\d{3,4}");
    }

    private boolean passesLuhnCheck(String pan) {
        int sum = 0;
        boolean alternate = false;
        for (int i = pan.length() - 1; i >= 0; i--) {
            int digit = pan.charAt(i) - '0';
            if (alternate) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            alternate = !alternate;
        }
        return sum % 10 == 0;
    }
}

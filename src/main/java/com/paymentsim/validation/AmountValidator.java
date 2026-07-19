package com.paymentsim.validation;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Validates transaction amounts and currency codes against configurable limits.
 */
public final class AmountValidator {

    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("INR", "USD", "EUR", "GBP");

    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;

    public AmountValidator() {
        this(new BigDecimal("1.00"), new BigDecimal("500000.00"));
    }

    public AmountValidator(BigDecimal minAmount, BigDecimal maxAmount) {
        if (minAmount.compareTo(maxAmount) > 0) {
            throw new IllegalArgumentException("minAmount cannot exceed maxAmount");
        }
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
    }

    public boolean isValidAmount(BigDecimal amount) {
        if (amount == null) {
            return false;
        }
        return amount.compareTo(minAmount) >= 0 && amount.compareTo(maxAmount) <= 0;
    }

    public boolean isSupportedCurrency(String currencyCode) {
        return currencyCode != null && SUPPORTED_CURRENCIES.contains(currencyCode.toUpperCase());
    }

    public BigDecimal getMinAmount() {
        return minAmount;
    }

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }
}

package com.paymentsim.validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link AmountValidator}.
 */
class AmountValidatorTest {

    private AmountValidator validator;

    @BeforeEach
    void setUp() {
        validator = new AmountValidator(new BigDecimal("1.00"), new BigDecimal("100000.00"));
    }

    @Test
    @DisplayName("Amount within range is valid")
    void amountWithinRangeIsValid() {
        assertTrue(validator.isValidAmount(new BigDecimal("500.00")));
    }

    @Test
    @DisplayName("Amount at the exact boundaries is valid (inclusive)")
    void boundaryAmountsAreValid() {
        assertTrue(validator.isValidAmount(new BigDecimal("1.00")));
        assertTrue(validator.isValidAmount(new BigDecimal("100000.00")));
    }

    @Test
    @DisplayName("Amount below minimum is invalid")
    void amountBelowMinimumIsInvalid() {
        assertFalse(validator.isValidAmount(new BigDecimal("0.50")));
    }

    @Test
    @DisplayName("Amount above maximum is invalid")
    void amountAboveMaximumIsInvalid() {
        assertFalse(validator.isValidAmount(new BigDecimal("100000.01")));
    }

    @Test
    @DisplayName("Null amount is invalid")
    void nullAmountIsInvalid() {
        assertFalse(validator.isValidAmount(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"INR", "usd", "EUR", "GBP"})
    @DisplayName("Supported currencies are accepted case-insensitively")
    void supportedCurrenciesAreAccepted(String currency) {
        assertTrue(validator.isSupportedCurrency(currency));
    }

    @ParameterizedTest
    @ValueSource(strings = {"XYZ", "BTC", ""})
    @DisplayName("Unsupported currency codes are rejected")
    void unsupportedCurrenciesAreRejected(String currency) {
        assertFalse(validator.isSupportedCurrency(currency));
    }

    @Test
    @DisplayName("Constructor rejects a min amount greater than max amount")
    void constructorRejectsInvertedRange() {
        assertThrows(IllegalArgumentException.class,
                () -> new AmountValidator(new BigDecimal("100"), new BigDecimal("50")));
    }
}

package com.paymentsim.validation;

import com.paymentsim.model.Card;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link CardValidator}.
 */
class CardValidatorTest {

    private final CardValidator validator = new CardValidator();

    @ParameterizedTest(name = "PAN {0} should pass Luhn check")
    @ValueSource(strings = {
            "4111111111111111", // well-known Visa test PAN
            "5500000000000004", // well-known Mastercard test PAN
            "340000000000009"   // well-known Amex test PAN
    })
    @DisplayName("Valid test PANs pass the Luhn checksum")
    void validPansPassLuhnCheck(String pan) {
        assertTrue(validator.isValidPan(pan));
    }

    @ParameterizedTest(name = "PAN {0} should fail Luhn check")
    @ValueSource(strings = {
            "4111111111111112", // last digit tampered, fails Luhn
            "1234567890123456", // random, not Luhn-valid
            "00000000000000000000" // 20 digits, exceeds max PAN length
    })
    @DisplayName("Invalid PANs fail the Luhn checksum or length check")
    void invalidPansFailLuhnCheck(String pan) {
        assertFalse(validator.isValidPan(pan));
    }

    @Test
    @DisplayName("Null or non-numeric PAN is rejected")
    void nullOrNonNumericPanIsRejected() {
        assertFalse(validator.isValidPan(null));
        assertFalse(validator.isValidPan("not-a-card-number"));
        assertFalse(validator.isValidPan(""));
    }

    @ParameterizedTest
    @CsvSource({
            "01,30,true",
            "12,25,true",
            "13,25,false", // invalid month
            "00,25,false"  // invalid month
    })
    @DisplayName("Expiry validation checks month range and digit format")
    void expiryValidation(String month, String year, boolean expectedValid) {
        assertEquals(expectedValid, validator.isValidExpiry(month, year));
    }

    @Test
    @DisplayName("CVV must be 3 or 4 numeric digits")
    void cvvValidation() {
        assertTrue(validator.isValidCvv("123"));
        assertTrue(validator.isValidCvv("1234"));
        assertFalse(validator.isValidCvv("12"));
        assertFalse(validator.isValidCvv("12a4"));
        assertFalse(validator.isValidCvv(null));
    }

    @Test
    @DisplayName("A fully valid card passes end-to-end validation")
    void validCardPassesFullValidation() {
        Card card = new Card("4111111111111111", "12", "30", "123");
        assertTrue(validator.isValidCard(card));
    }

    @Test
    @DisplayName("A card with a bad CVV fails full validation even with a valid PAN")
    void cardWithBadCvvFailsFullValidation() {
        Card card = new Card("4111111111111111", "12", "30", "1");
        assertFalse(validator.isValidCard(card));
    }
}

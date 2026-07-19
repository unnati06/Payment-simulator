package com.paymentsim.service;

import com.paymentsim.iso8583.ISO8583Parser;
import com.paymentsim.model.Card;
import com.paymentsim.model.TransactionRequest;
import com.paymentsim.model.TransactionResult;
import com.paymentsim.model.TransactionStatus;
import com.paymentsim.validation.AmountValidator;
import com.paymentsim.validation.CardValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link PaymentProcessor}, using a fixed reference month so
 * expiry-based tests are deterministic regardless of when they run.
 */
class PaymentProcessorTest {

    private static final YearMonth FIXED_REFERENCE_MONTH = YearMonth.of(2026, 7);

    private PaymentProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new PaymentProcessor(new CardValidator(), new AmountValidator(),
                new ISO8583Parser(), FIXED_REFERENCE_MONTH);
    }

    private TransactionRequest validRequest(String stan) {
        Card card = new Card("4111111111111111", "12", "30", "123");
        return new TransactionRequest("MERCHANT001", card, new BigDecimal("999.00"), "INR", stan);
    }

    @Test
    @DisplayName("A fully valid transaction is approved with an authorization code")
    void validTransactionIsApproved() {
        TransactionResult result = processor.authorize(validRequest("000001"));

        assertEquals(TransactionStatus.APPROVED, result.getStatus());
        assertTrue(result.isApproved());
        assertNotNull(result.getAuthorizationCode());
        assertTrue(result.getAuthorizationCode().startsWith("AUTH"));
    }

    @Test
    @DisplayName("A transaction with an invalid PAN is declined")
    void invalidPanIsDeclined() {
        Card badCard = new Card("1234567890123456", "12", "30", "123");
        TransactionRequest request = new TransactionRequest("MERCHANT001", badCard,
                new BigDecimal("999.00"), "INR", "000002");

        TransactionResult result = processor.authorize(request);

        assertEquals(TransactionStatus.DECLINED_INVALID_CARD, result.getStatus());
        assertNull(result.getAuthorizationCode());
    }

    @Test
    @DisplayName("A transaction with an expired card is declined")
    void expiredCardIsDeclined() {
        Card expiredCard = new Card("4111111111111111", "01", "20", "123"); // Jan 2020
        TransactionRequest request = new TransactionRequest("MERCHANT001", expiredCard,
                new BigDecimal("999.00"), "INR", "000003");

        TransactionResult result = processor.authorize(request);

        assertEquals(TransactionStatus.DECLINED_EXPIRED_CARD, result.getStatus());
    }

    @Test
    @DisplayName("A transaction with an amount below the minimum is declined")
    void amountBelowMinimumIsDeclined() {
        Card card = new Card("4111111111111111", "12", "30", "123");
        TransactionRequest request = new TransactionRequest("MERCHANT001", card,
                new BigDecimal("0.10"), "INR", "000004");

        TransactionResult result = processor.authorize(request);

        assertEquals(TransactionStatus.DECLINED_INVALID_AMOUNT, result.getStatus());
    }

    @Test
    @DisplayName("A transaction in an unsupported currency is declined")
    void unsupportedCurrencyIsDeclined() {
        Card card = new Card("4111111111111111", "12", "30", "123");
        TransactionRequest request = new TransactionRequest("MERCHANT001", card,
                new BigDecimal("999.00"), "BTC", "000005");

        TransactionResult result = processor.authorize(request);

        assertEquals(TransactionStatus.DECLINED_UNSUPPORTED_CURRENCY, result.getStatus());
    }

    @Test
    @DisplayName("A duplicate STAN (replayed transaction) is flagged as a system error on the second attempt")
    void duplicateStanIsFlaggedOnSecondAttempt() {
        TransactionResult first = processor.authorize(validRequest("000099"));
        TransactionResult second = processor.authorize(validRequest("000099"));

        assertTrue(first.isApproved());
        assertEquals(TransactionStatus.FAILED_SYSTEM_ERROR, second.getStatus());
    }

    @Test
    @DisplayName("Authorizing a null request throws a gateway exception")
    void nullRequestThrowsGatewayException() {
        org.junit.jupiter.api.Assertions.assertThrows(PaymentGatewayException.class,
                () -> processor.authorize(null));
    }
}

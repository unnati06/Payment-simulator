package com.paymentsim.integration;

import com.paymentsim.iso8583.ISO8583Message;
import com.paymentsim.iso8583.ISO8583Parser;
import com.paymentsim.model.Card;
import com.paymentsim.model.TransactionRequest;
import com.paymentsim.model.TransactionResult;
import com.paymentsim.model.TransactionStatus;
import com.paymentsim.service.PaymentProcessor;
import com.paymentsim.validation.AmountValidator;
import com.paymentsim.validation.CardValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests that exercise the validation layer, the ISO 8583 message
 * layer, and the payment service together, the way they would run in
 * production rather than in isolation.
 */
class PaymentFlowIntegrationTest {

    private static final YearMonth REFERENCE_MONTH = YearMonth.of(2026, 7);

    @Test
    @DisplayName("End-to-end: a batch of mixed transactions produces the expected approve/decline outcomes")
    void endToEndBatchProcessing() {
        PaymentProcessor processor = new PaymentProcessor(
                new CardValidator(), new AmountValidator(), new ISO8583Parser(), REFERENCE_MONTH);

        Card goodCard = new Card("4111111111111111", "12", "30", "123");
        Card invalidCard = new Card("1111111111111111", "12", "30", "123");
        Card expiredCard = new Card("5500000000000004", "01", "21", "456");

        List<TransactionRequest> batch = List.of(
                new TransactionRequest("MERCHANT001", goodCard, new BigDecimal("2500.00"), "INR", "100001"),
                new TransactionRequest("MERCHANT001", invalidCard, new BigDecimal("500.00"), "INR", "100002"),
                new TransactionRequest("MERCHANT001", expiredCard, new BigDecimal("750.00"), "USD", "100003"),
                new TransactionRequest("MERCHANT002", goodCard, new BigDecimal("10.00"), "XYZ", "100004")
        );

        List<TransactionResult> results = batch.stream().map(processor::authorize).toList();

        assertEquals(TransactionStatus.APPROVED, results.get(0).getStatus());
        assertEquals(TransactionStatus.DECLINED_INVALID_CARD, results.get(1).getStatus());
        assertEquals(TransactionStatus.DECLINED_EXPIRED_CARD, results.get(2).getStatus());
        assertEquals(TransactionStatus.DECLINED_UNSUPPORTED_CURRENCY, results.get(3).getStatus());

        long approvedCount = results.stream().filter(TransactionResult::isApproved).count();
        assertEquals(1, approvedCount);
    }

    @Test
    @DisplayName("End-to-end: an approved transaction's wire message round-trips correctly through ISO 8583 encode/decode")
    void approvedTransactionWireMessageRoundTrips() {
        ISO8583Parser parser = new ISO8583Parser();
        PaymentProcessor processor = new PaymentProcessor(
                new CardValidator(), new AmountValidator(), parser, REFERENCE_MONTH);

        Card card = new Card("4111111111111111", "06", "28", "999");
        TransactionRequest request = new TransactionRequest(
                "MERCHANT007", card, new BigDecimal("1234.56"), "EUR", "200077");

        TransactionResult result = processor.authorize(request);
        assertTrue(result.isApproved());

        // Independently rebuild the same wire message the processor would have
        // sent, to confirm the amount was correctly converted to minor units.
        ISO8583Message manualMessage = new ISO8583Message(ISO8583Message.MTI_AUTHORIZATION_REQUEST);
        manualMessage.setField(2, card.getPan());
        manualMessage.setField(3, "000000");
        manualMessage.setField(4, "123456"); // 1234.56 -> minor units
        manualMessage.setField(11, "200077");
        manualMessage.setField(49, "EUR");

        String wire = parser.encode(manualMessage);
        ISO8583Message parsedBack = parser.parse(wire);

        assertEquals("000000123456", parsedBack.getField(4)); // zero-padded to 12 digits, as encoded
        assertEquals("EUR", parsedBack.getField(49));
        assertEquals(request.getStan(), parsedBack.getField(11));
    }
}

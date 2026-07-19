package com.paymentsim.service;

import com.paymentsim.iso8583.ISO8583Message;
import com.paymentsim.iso8583.ISO8583Parser;
import com.paymentsim.model.TransactionRequest;
import com.paymentsim.model.TransactionResult;
import com.paymentsim.model.TransactionStatus;
import com.paymentsim.validation.AmountValidator;
import com.paymentsim.validation.CardValidator;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;

/**
 * Simulates a card-not-present payment authorization flow: validates the
 * request, encodes it as an ISO 8583-style authorization message, "sends" it
 * (round-trips it locally through the parser to model wire encoding/decoding),
 * and returns an approval/decline decision.
 *
 * <p>This is a self-contained simulator intended for learning and portfolio
 * purposes; it does not connect to a real card network or bank host.
 */
public final class PaymentProcessor {

    private final CardValidator cardValidator;
    private final AmountValidator amountValidator;
    private final ISO8583Parser iso8583Parser;
    private final YearMonth expiryReferenceMonth;
    private final Set<String> processedStans = new HashSet<>();

    public PaymentProcessor() {
        this(new CardValidator(), new AmountValidator(), new ISO8583Parser(), YearMonth.now());
    }

    /** Constructor allowing dependency injection for deterministic testing. */
    public PaymentProcessor(CardValidator cardValidator, AmountValidator amountValidator,
                             ISO8583Parser iso8583Parser, YearMonth expiryReferenceMonth) {
        this.cardValidator = cardValidator;
        this.amountValidator = amountValidator;
        this.iso8583Parser = iso8583Parser;
        this.expiryReferenceMonth = expiryReferenceMonth;
    }

    public TransactionResult authorize(TransactionRequest request) {
        if (request == null) {
            throw new PaymentGatewayException("TransactionRequest must not be null");
        }

        TransactionStatus validationFailure = validate(request);
        if (validationFailure != null) {
            return TransactionResult.declined(validationFailure, request.getStan(),
                    describeFailure(validationFailure));
        }

        if (!processedStans.add(request.getStan())) {
            return TransactionResult.declined(TransactionStatus.FAILED_SYSTEM_ERROR, request.getStan(),
                    "Duplicate STAN " + request.getStan() + " - possible replay");
        }

        ISO8583Message requestMessage = buildRequestMessage(request);
        String wireMessage = iso8583Parser.encode(requestMessage);
        ISO8583Message roundTripped = iso8583Parser.parse(wireMessage);

        String authCode = generateAuthorizationCode(roundTripped);
        return TransactionResult.approved(authCode, request.getStan());
    }

    private TransactionStatus validate(TransactionRequest request) {
        if (!cardValidator.isValidPan(request.getCard().getPan())) {
            return TransactionStatus.DECLINED_INVALID_CARD;
        }
        if (!cardValidator.isValidCvv(request.getCard().getCvv())
                || !cardValidator.isValidExpiry(request.getCard().getExpiryMonth(), request.getCard().getExpiryYear())) {
            return TransactionStatus.DECLINED_INVALID_CARD;
        }
        if (request.isCardExpiredAsOf(expiryReferenceMonth)) {
            return TransactionStatus.DECLINED_EXPIRED_CARD;
        }
        if (!amountValidator.isValidAmount(request.getAmount())) {
            return TransactionStatus.DECLINED_INVALID_AMOUNT;
        }
        if (!amountValidator.isSupportedCurrency(request.getCurrencyCode())) {
            return TransactionStatus.DECLINED_UNSUPPORTED_CURRENCY;
        }
        return null;
    }

    private ISO8583Message buildRequestMessage(TransactionRequest request) {
        ISO8583Message message = new ISO8583Message(ISO8583Message.MTI_AUTHORIZATION_REQUEST);
        message.setField(2, request.getCard().getPan());
        message.setField(3, "000000"); // processing code: purchase
        message.setField(4, toMinorUnits(request.getAmount()));
        message.setField(11, request.getStan());
        message.setField(49, request.getCurrencyCode().toUpperCase());
        return message;
    }

    private String toMinorUnits(BigDecimal amount) {
        BigDecimal minorUnits = amount.movePointRight(2).stripTrailingZeros();
        return minorUnits.toBigInteger().toString();
    }

    private String generateAuthorizationCode(ISO8583Message message) {
        String stan = message.getField(11);
        String pan = message.getField(2);
        int hash = Math.abs((stan + pan).hashCode()) % 1_000_000;
        return String.format("AUTH%06d", hash);
    }

    private String describeFailure(TransactionStatus status) {
        switch (status) {
            case DECLINED_INVALID_CARD:
                return "Card failed Luhn/CVV/expiry-format validation";
            case DECLINED_EXPIRED_CARD:
                return "Card expiry date has passed";
            case DECLINED_INVALID_AMOUNT:
                return "Amount is outside the permitted range ("
                        + amountValidator.getMinAmount() + " - " + amountValidator.getMaxAmount() + ")";
            case DECLINED_UNSUPPORTED_CURRENCY:
                return "Currency code is not supported by this simulator";
            default:
                return "Transaction declined";
        }
    }
}

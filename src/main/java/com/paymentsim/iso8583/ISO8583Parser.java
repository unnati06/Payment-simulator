package com.paymentsim.iso8583;

/**
 * Encodes and decodes {@link ISO8583Message} instances to/from a simplified,
 * fixed-width wire format:
 *
 * <pre>
 * MTI(4) | PAN_LEN(2) | PAN(PAN_LEN) | PROC_CODE(6) | AMOUNT(12) | STAN(6) | CURRENCY(3) [| RESP_CODE(2)]
 * </pre>
 *
 * <p>RESP_CODE (DE39) is only present when the MTI is a response message
 * ("...10" per ISO 8583 class code conventions, e.g. 0110).
 *
 * <p>This mirrors the structure of real ISO 8583 processing without implementing
 * the full bitmap/TLV wire protocol, so it is safe to use for training, demos,
 * and unit-testable payment simulations.
 */
public final class ISO8583Parser {

    private static final int MTI_LEN = 4;
    private static final int PAN_LEN_FIELD = 2;
    private static final int PROC_CODE_LEN = 6;
    private static final int AMOUNT_LEN = 12;
    private static final int STAN_LEN = 6;
    private static final int CURRENCY_LEN = 3;
    private static final int RESP_CODE_LEN = 2;

    /** Encodes a message into the fixed-width wire format. */
    public String encode(ISO8583Message message) {
        if (message.getMti() == null || message.getMti().length() != MTI_LEN) {
            throw new ISO8583ParseException("MTI must be exactly " + MTI_LEN + " digits");
        }
        String pan = requireField(message, 2, "PAN (DE2)");
        String procCode = pad(requireField(message, 3, "Processing Code (DE3)"), PROC_CODE_LEN);
        String amount = padNumeric(requireField(message, 4, "Amount (DE4)"), AMOUNT_LEN);
        String stan = pad(requireField(message, 11, "STAN (DE11)"), STAN_LEN);
        String currency = pad(requireField(message, 49, "Currency Code (DE49)"), CURRENCY_LEN);

        StringBuilder sb = new StringBuilder();
        sb.append(message.getMti());
        sb.append(String.format("%02d", pan.length()));
        sb.append(pan);
        sb.append(procCode);
        sb.append(amount);
        sb.append(stan);
        sb.append(currency);

        if (isResponseMti(message.getMti()) && message.hasField(39)) {
            sb.append(pad(message.getField(39), RESP_CODE_LEN));
        }
        return sb.toString();
    }

    /** Parses a fixed-width wire message back into an {@link ISO8583Message}. */
    public ISO8583Message parse(String raw) {
        if (raw == null) {
            throw new ISO8583ParseException("Raw message must not be null");
        }
        int cursor = 0;
        try {
            String mti = slice(raw, cursor, MTI_LEN, "MTI");
            cursor += MTI_LEN;

            int panLen = Integer.parseInt(slice(raw, cursor, PAN_LEN_FIELD, "PAN length"));
            cursor += PAN_LEN_FIELD;

            String pan = slice(raw, cursor, panLen, "PAN");
            cursor += panLen;

            String procCode = slice(raw, cursor, PROC_CODE_LEN, "Processing Code");
            cursor += PROC_CODE_LEN;

            String amount = slice(raw, cursor, AMOUNT_LEN, "Amount");
            cursor += AMOUNT_LEN;

            String stan = slice(raw, cursor, STAN_LEN, "STAN");
            cursor += STAN_LEN;

            String currency = slice(raw, cursor, CURRENCY_LEN, "Currency");
            cursor += CURRENCY_LEN;

            ISO8583Message message = new ISO8583Message(mti);
            message.setField(2, pan);
            message.setField(3, procCode);
            message.setField(4, amount);
            message.setField(11, stan);
            message.setField(49, currency);

            if (isResponseMti(mti) && cursor + RESP_CODE_LEN <= raw.length()) {
                String responseCode = slice(raw, cursor, RESP_CODE_LEN, "Response Code");
                message.setField(39, responseCode);
            }
            return message;
        } catch (ISO8583ParseException e) {
            throw e;
        } catch (Exception e) {
            throw new ISO8583ParseException("Malformed ISO 8583 message: " + e.getMessage(), e);
        }
    }

    private boolean isResponseMti(String mti) {
        return mti != null && mti.length() == 4 && mti.endsWith("10") && !mti.startsWith("0800");
    }

    private String requireField(ISO8583Message message, int field, String label) {
        String value = message.getField(field);
        if (value == null || value.isEmpty()) {
            throw new ISO8583ParseException(label + " is required to encode this message");
        }
        return value;
    }

    private String slice(String raw, int start, int length, String fieldName) {
        if (start + length > raw.length()) {
            throw new ISO8583ParseException(
                    "Message too short while reading field " + fieldName
                            + " (expected " + length + " chars at offset " + start + ")");
        }
        return raw.substring(start, start + length);
    }

    private String pad(String value, int length) {
        if (value.length() > length) {
            throw new ISO8583ParseException("Value '" + value + "' exceeds max length " + length);
        }
        return String.format("%-" + length + "s", value).replace(' ', '0');
    }

    private String padNumeric(String value, int length) {
        if (!value.matches("\\d+")) {
            throw new ISO8583ParseException("Amount field must be numeric, got: " + value);
        }
        if (value.length() > length) {
            throw new ISO8583ParseException("Amount '" + value + "' exceeds max length " + length);
        }
        return String.format("%" + length + "s", value).replace(' ', '0');
    }
}

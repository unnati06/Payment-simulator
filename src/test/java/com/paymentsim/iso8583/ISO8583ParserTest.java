package com.paymentsim.iso8583;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link ISO8583Parser}, covering encode/decode round-tripping
 * and malformed-message handling.
 */
class ISO8583ParserTest {

    private final ISO8583Parser parser = new ISO8583Parser();

    @Test
    @DisplayName("Encoding then parsing an authorization request preserves all fields")
    void encodeThenParseRoundTripsAuthorizationRequest() {
        ISO8583Message original = new ISO8583Message(ISO8583Message.MTI_AUTHORIZATION_REQUEST);
        original.setField(2, "4111111111111111");
        original.setField(3, "000000");
        original.setField(4, "150000");
        original.setField(11, "000042");
        original.setField(49, "INR");

        String wire = parser.encode(original);
        ISO8583Message parsed = parser.parse(wire);

        assertEquals(original.getMti(), parsed.getMti());
        assertEquals("4111111111111111", parsed.getField(2));
        assertEquals("000000", parsed.getField(3));
        assertEquals("000000150000", parsed.getField(4)); // zero-padded to 12 digits, as encoded
        assertEquals("000042", parsed.getField(11));
        assertEquals("INR", parsed.getField(49));
    }

    @Test
    @DisplayName("Encoding a response message includes the response code field")
    void encodingResponseMessageIncludesResponseCode() {
        ISO8583Message response = new ISO8583Message(ISO8583Message.MTI_AUTHORIZATION_RESPONSE);
        response.setField(2, "4111111111111111");
        response.setField(3, "000000");
        response.setField(4, "150000");
        response.setField(11, "000042");
        response.setField(49, "INR");
        response.setField(39, "00"); // approved

        String wire = parser.encode(response);
        ISO8583Message parsed = parser.parse(wire);

        assertEquals("00", parsed.getField(39));
    }

    @Test
    @DisplayName("Encoding without a required field throws a parse exception")
    void encodingWithMissingFieldThrowsException() {
        ISO8583Message incomplete = new ISO8583Message(ISO8583Message.MTI_AUTHORIZATION_REQUEST);
        incomplete.setField(2, "4111111111111111");
        // Missing DE3, DE4, DE11, DE49

        assertThrows(ISO8583ParseException.class, () -> parser.encode(incomplete));
    }

    @Test
    @DisplayName("Parsing a truncated wire message throws a parse exception")
    void parsingTruncatedMessageThrowsException() {
        String tooShort = "0100" + "16" + "4111111111111111"; // missing all remaining fields
        assertThrows(ISO8583ParseException.class, () -> parser.parse(tooShort));
    }

    @Test
    @DisplayName("Parsing a null message throws a parse exception")
    void parsingNullThrowsException() {
        assertThrows(ISO8583ParseException.class, () -> parser.parse(null));
    }

    @Test
    @DisplayName("Amount field is zero-padded to 12 digits on encode")
    void amountFieldIsZeroPaddedOnEncode() {
        ISO8583Message message = new ISO8583Message(ISO8583Message.MTI_AUTHORIZATION_REQUEST);
        message.setField(2, "4111111111111111");
        message.setField(3, "000000");
        message.setField(4, "500"); // 5.00 in minor units
        message.setField(11, "000001");
        message.setField(49, "USD");

        String wire = parser.encode(message);
        // MTI(4) + PAN_LEN(2) + PAN(16) = offset 22 for processing code(6) -> amount starts at 28
        String amountSegment = wire.substring(28, 40);

        assertEquals("000000000500", amountSegment);
        assertTrue(amountSegment.length() == 12);
    }
}

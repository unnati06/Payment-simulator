package com.paymentsim.iso8583;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A simplified in-memory representation of an ISO 8583 financial message.
 *
 * <p>This is a teaching/simulation model of the ISO 8583 standard used across the
 * card payments industry, not a certified implementation. It models the Message
 * Type Indicator (MTI) plus a subset of the most commonly used data elements:
 *
 * <ul>
 *   <li>DE2  - Primary Account Number (PAN)</li>
 *   <li>DE3  - Processing Code</li>
 *   <li>DE4  - Transaction Amount (minor units, e.g. paise/cents)</li>
 *   <li>DE11 - System Trace Audit Number (STAN)</li>
 *   <li>DE39 - Response Code</li>
 *   <li>DE49 - Currency Code (ISO 4217 alpha)</li>
 * </ul>
 */
public final class ISO8583Message {

    public static final String MTI_AUTHORIZATION_REQUEST = "0100";
    public static final String MTI_AUTHORIZATION_RESPONSE = "0110";

    private final String mti;
    private final Map<Integer, String> dataElements = new LinkedHashMap<>();

    public ISO8583Message(String mti) {
        this.mti = mti;
    }

    public String getMti() {
        return mti;
    }

    public ISO8583Message setField(int fieldNumber, String value) {
        dataElements.put(fieldNumber, value);
        return this;
    }

    public String getField(int fieldNumber) {
        return dataElements.get(fieldNumber);
    }

    public boolean hasField(int fieldNumber) {
        return dataElements.containsKey(fieldNumber);
    }

    public Map<Integer, String> getDataElements() {
        return new LinkedHashMap<>(dataElements);
    }

    @Override
    public String toString() {
        return "ISO8583Message{mti=" + mti + ", fields=" + dataElements + "}";
    }
}

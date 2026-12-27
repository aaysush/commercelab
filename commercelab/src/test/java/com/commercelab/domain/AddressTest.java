package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AddressTest {

    private Address valid() {
        return new Address("12 MG Road", "Bengaluru", "Karnataka", "560001");
    }

    // A fully valid address is created and keeps its values.
    @Test
    void validAddressKeepsItsValues() {
        Address a = valid();
        assertEquals("Bengaluru", a.city());
        assertEquals("560001", a.pincode());
    }

    // Blank or null text fields are rejected: a parcel cannot be sent to "nowhere".
    @Test
    void blankLine1IsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Address(" ", "Bengaluru", "Karnataka", "560001"));
    }

    @Test
    void nullCityIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Address("12 MG Road", null, "Karnataka", "560001"));
    }

    @Test
    void blankStateIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Address("12 MG Road", "Bengaluru", "", "560001"));
    }

    // Pincode must be exactly 6 digits.
    @Test
    void nullPincodeIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Address("12 MG Road", "Bengaluru", "Karnataka", null));
    }

    @Test
    void shortPincodeIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Address("12 MG Road", "Bengaluru", "Karnataka", "5600"));
    }

    @Test
    void longPincodeIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Address("12 MG Road", "Bengaluru", "Karnataka", "5600011"));
    }

    @Test
    void pincodeWithLettersIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Address("12 MG Road", "Bengaluru", "Karnataka", "56000A"));
    }

    // Records generate equals/hashCode from all fields.
    @Test
    void addressesWithSameValuesAreEqual() {
        assertEquals(valid(), valid());
        assertEquals(valid().hashCode(), valid().hashCode());
    }

    @Test
    void addressesWithDifferentValuesAreNotEqual() {
        assertNotEquals(valid(), new Address("12 MG Road", "Mysuru", "Karnataka", "560001"));
    }
}

package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FlatDiscountTest {

    private Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }

    private FlatDiscount flat(String value) {
        return new FlatDiscount(new BigDecimal(value));
    }

    @Test
    void flat150Off1000Gives850() {
        assertEquals(money("850.00"), flat("150").apply(money("1000.00")));
    }

    // A discount bigger than the total must never give a negative price.
    @Test
    void discountBiggerThanTotalGivesZero() {
        assertEquals(money("0.00"), flat("2000").apply(money("1000.00")));
    }

    @Test
    void discountEqualToTotalGivesZero() {
        assertEquals(money("0.00"), flat("1000").apply(money("1000.00")));
    }

    @Test
    void zeroDiscountLeavesTotalUnchanged() {
        assertEquals(money("1000.00"), flat("0").apply(money("1000.00")));
    }

    @Test
    void decimalDiscountWorks() {
        assertEquals(money("949.50"), flat("50.50").apply(money("1000.00")));
    }

    @Test
    void nullDiscountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FlatDiscount(null));
    }

    @Test
    void applyNullIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> flat("100").apply(null));
    }

    // Edge case: a negative flat discount would RAISE the price. It must be refused.
    @Test
    void negativeDiscountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> flat("-50"));
    }
}

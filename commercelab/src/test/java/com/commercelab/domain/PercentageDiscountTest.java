package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PercentageDiscountTest {

    private Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }

    private PercentageDiscount percent(String value) {
        return new PercentageDiscount(new BigDecimal(value));
    }

    @Test
    void tenPercentOff1000Gives900() {
        assertEquals(money("900.00"), percent("10").apply(money("1000.00")));
    }

    @Test
    void zeroPercentLeavesTotalUnchanged() {
        assertEquals(money("1000.00"), percent("0").apply(money("1000.00")));
    }

    @Test
    void hundredPercentGivesZero() {
        assertEquals(money("0.00"), percent("100").apply(money("1000.00")));
    }

    // 999.99 x 12.5% = 124.99875 off, leaving 874.99125 which rounds to 874.99.
    @Test
    void resultIsRoundedToTwoDecimals() {
        assertEquals(money("874.99"), percent("12.5").apply(money("999.99")));
    }

    // 1/3 style value: 33.33% of 100.00 leaves 66.67 exactly.
    @Test
    void fractionalPercentWorks() {
        assertEquals(money("66.67"), percent("33.33").apply(money("100.00")));
    }

    @Test
    void discountOnZeroTotalIsZero() {
        assertEquals(money("0.00"), percent("10").apply(money("0")));
    }

    @Test
    void negativePercentIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> percent("-1"));
    }

    @Test
    void percentAbove100IsRejected() {
        assertThrows(IllegalArgumentException.class, () -> percent("101"));
    }

    @Test
    void nullPercentIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PercentageDiscount(null));
    }

    @Test
    void applyNullIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> percent("10").apply(null));
    }
}

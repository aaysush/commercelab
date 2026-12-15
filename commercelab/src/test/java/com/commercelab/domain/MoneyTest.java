package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

public class MoneyTest {

    // Small helper so each test stays short: money("500") instead of a long constructor call.
    private Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }

    // ---------- constructor ----------

    @Test
    void amountIsStoredWithTwoDecimalPlaces() {
        assertEquals(new BigDecimal("500.00"), money("500").getAmount());
    }

    @Test
    void amountIsRoundedHalfUp() {
        assertEquals(new BigDecimal("10.01"), money("10.005").getAmount());
    }

    @Test
    void zeroIsAllowed() {
        assertEquals(new BigDecimal("0.00"), money("0").getAmount());
    }

    @Test
    void negativeAmountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> money("-1"));
    }

    @Test
    void nullAmountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Money(null));
    }

    // ---------- add ----------

    @Test
    void addTest() {
        Money result = money("500").add(money("400"));
        assertEquals(new BigDecimal("900.00"), result.getAmount());
    }

    @Test
    void addNullIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> money("500").add(null));
    }

    @Test
    void addDoesNotChangeOriginal() {
        Money original = money("500");
        original.add(money("100"));
        assertEquals(new BigDecimal("500.00"), original.getAmount());
    }

    // ---------- multiply ----------

    @Test
    void multiplyTest() {
        Money result = money("500").multiply(10);
        assertEquals(new BigDecimal("5000.00"), result.getAmount());
    }

    @Test
    void multiplyByZeroGivesZero() {
        assertEquals(new BigDecimal("0.00"), money("500").multiply(0).getAmount());
    }

    @Test
    void multiplyByNegativeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> money("500").multiply(-1));
    }

    // ---------- subtract ----------

    @Test
    void subtractTest() {
        Money result = money("500").subtract(money("200"));
        assertEquals(new BigDecimal("300.00"), result.getAmount());
    }

    @Test
    void subtractToExactlyZeroIsAllowed() {
        Money result = money("500").subtract(money("500"));
        assertEquals(new BigDecimal("0.00"), result.getAmount());
    }

    @Test
    void subtractMoreThanAvailableIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> money("200").subtract(money("500")));
    }

    @Test
    void subtractNullIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> money("500").subtract(null));
    }

    // ---------- equals / hashCode ----------

    @Test
    void sameAmountIsEqual() {
        assertEquals(money("10"), money("10.00"));
    }

    @Test
    void differentAmountIsNotEqual() {
        assertNotEquals(money("10"), money("11"));
    }

    @Test
    void moneyIsNotEqualToNull() {
        assertNotEquals(null, money("10"));
    }

    @Test
    void moneyIsNotEqualToADifferentType() {
        assertNotEquals("10.00", money("10"));
    }

    @Test
    void moneyIsEqualToItself() {
        Money m = money("10");
        assertEquals(m, m);
    }

    @Test
    void equalMoneyHasSameHashCode() {
        assertEquals(money("10").hashCode(), money("10.00").hashCode());
    }

    @Test
    void equalMoneyIsStoredOnlyOnceInASet() {
        Set<Money> set = new HashSet<>();
        set.add(money("10"));
        set.add(money("10.00"));
        assertEquals(1, set.size());
    }

    // ---------- isGreaterThan ----------

    @Test
    void biggerAmountIsGreater() {
        assertTrue(money("500").isGreaterThan(money("400")));
    }

    @Test
    void smallerAmountIsNotGreater() {
        assertFalse(money("400").isGreaterThan(money("500")));
    }

    @Test
    void equalAmountIsNotGreater() {
        assertFalse(money("500").isGreaterThan(money("500")));
    }

    @Test
    void isGreaterThanNullIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> money("500").isGreaterThan(null));
    }

    // ---------- toString ----------

    @Test
    void toStringShowsTheAmount() {
        assertTrue(money("500").toString().contains("500.00"));
    }
}

package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

public class ProductTest {

    @Test
    void productsWithSameSkuAreEqual() {
        Money price = new Money(new BigDecimal("499.00"));
        Product a = new Product("TSHIRT-M", "Blue T-shirt", price);
        Product b = new Product("TSHIRT-M", "Renamed", price);

        assertEquals(a, b);
    }
}

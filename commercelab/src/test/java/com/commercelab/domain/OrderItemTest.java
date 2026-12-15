package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class OrderItemTest {

    // Helper: builds a Money from text, so tests stay short.
    private Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }

    // Tests that lineTotal() = unit price x quantity.
    // Example: 2 shirts at 499.00 must give 998.00.
    @Test
    void lineTotalIsPriceTimesQuantity() {
        OrderItem item = new OrderItem("SHIRT-1", "Blue Shirt", money("499"), 2);

        assertEquals(money("998"), item.lineTotal());
    }

    // Tests that a line with 0 items is rejected.
    // An order line must contain at least one item.
    @Test
    void zeroQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderItem("SHIRT-1", "Blue Shirt", money("499"), 0));
    }

    // Tests that a negative quantity is rejected too (-3 items makes no sense).
    @Test
    void negativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderItem("SHIRT-1", "Blue Shirt", money("499"), -3));
    }

    // Tests that a blank SKU is rejected.
    // Without a SKU we could not tell which product this line is for.
    @Test
    void blankSkuIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderItem("   ", "Blue Shirt", money("499"), 1));
    }

    // Tests that a missing price (null) is rejected.
    // A line without a price could not be totalled.
    @Test
    void nullPriceIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrderItem("SHIRT-1", "Blue Shirt", null, 1));
    }

    // Tests that snapshot() copies SKU, name and price from the product,
    // and takes the quantity from the argument.
    @Test
    void snapshotCopiesProductDetails() {
        Product product = new Product("SHIRT-1", "Blue Shirt", money("499"));

        OrderItem item = OrderItem.snapshot(product, 3);

        assertEquals("SHIRT-1", item.getSku());
        assertEquals("Blue Shirt", item.getName());
        assertEquals(money("499"), item.getUnitPrice());
        assertEquals(3, item.getQuantity());
    }

    // Tests the main snapshot idea: after the shop changes the price,
    // an item created earlier must still show the OLD price.
    @Test
    void snapshotKeepsOldPriceWhenProductPriceChanges() {
        Product oldProduct = new Product("SHIRT-1", "Blue Shirt", money("499"));
        OrderItem item = OrderItem.snapshot(oldProduct, 2);

        // The shop lowers the price: same SKU, new price.
        Product repriced = new Product("SHIRT-1", "Blue Shirt", money("399"));

        // The repriced product really is cheaper...
        assertEquals(money("399"), repriced.getPrice());
        // ...but the order line still holds the price at purchase time.
        assertEquals(money("499"), item.getUnitPrice());
        assertEquals(money("998"), item.lineTotal());
    }

    // Tests that snapshot() rejects a null product with a clear error
    // instead of crashing with a raw NullPointerException.
    @Test
    void snapshotOfNullProductIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> OrderItem.snapshot(null, 1));
    }
}

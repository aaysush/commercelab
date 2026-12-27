package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CartTest {

    // ---------- new cart ----------

    @Test
    void newCartIsEmpty() {
        Cart cart = new Cart();
        assertTrue(cart.isEmpty());
        assertEquals(0, cart.totalItems());
    }

    // ---------- addCart ----------

    @Test
    void addStoresANewSku() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 2);
        assertEquals(2, cart.quantityOf("SHIRT-1"));
        assertFalse(cart.isEmpty());
    }

    // Adding the same SKU again merges the quantities: 2 + 3 = 5.
    @Test
    void addingTheSameSkuTwiceMergesQuantities() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 2);
        cart.addCart("SHIRT-1", 3);
        assertEquals(5, cart.quantityOf("SHIRT-1"));
        assertEquals(1, cart.getItems().size());
    }

    @Test
    void addWithZeroQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Cart().addCart("SHIRT-1", 0));
    }

    @Test
    void addWithNegativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Cart().addCart("SHIRT-1", -1));
    }

    @Test
    void addWithBlankSkuIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Cart().addCart(" ", 1));
    }

    @Test
    void addWithNullSkuIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Cart().addCart(null, 1));
    }

    // A rejected add must leave the cart untouched.
    @Test
    void rejectedAddLeavesCartUnchanged() {
        Cart cart = new Cart();
        assertThrows(IllegalArgumentException.class, () -> cart.addCart("SHIRT-1", 0));
        assertTrue(cart.isEmpty());
    }

    // ---------- setQuantity ----------

    // set replaces the quantity, it does not add to it.
    @Test
    void setQuantityReplacesTheQuantity() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 5);
        cart.setQuantity("SHIRT-1", 2);
        assertEquals(2, cart.quantityOf("SHIRT-1"));
    }

    @Test
    void setQuantityCanCreateANewEntry() {
        Cart cart = new Cart();
        cart.setQuantity("MUG-7", 3);
        assertEquals(3, cart.quantityOf("MUG-7"));
    }

    // Zero means "I don't want it any more", so the item disappears.
    @Test
    void setQuantityToZeroRemovesTheItem() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 5);
        cart.setQuantity("SHIRT-1", 0);
        assertEquals(0, cart.quantityOf("SHIRT-1"));
        assertTrue(cart.isEmpty());
    }

    @Test
    void setQuantityToZeroOnMissingSkuDoesNothing() {
        Cart cart = new Cart();
        cart.setQuantity("SHIRT-1", 0);
        assertTrue(cart.isEmpty());
    }

    @Test
    void setNegativeQuantityIsRejectedAndKeepsOldValue() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 5);
        assertThrows(IllegalArgumentException.class, () -> cart.setQuantity("SHIRT-1", -1));
        assertEquals(5, cart.quantityOf("SHIRT-1"));
    }

    @Test
    void setQuantityWithBlankSkuIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Cart().setQuantity("", 1));
    }

    // ---------- removeCart ----------

    @Test
    void removeTakesTheItemOut() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 2);
        cart.removeCart("SHIRT-1");
        assertTrue(cart.isEmpty());
    }

    @Test
    void removeOfMissingSkuDoesNothing() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 2);
        cart.removeCart("MUG-7");
        assertEquals(2, cart.quantityOf("SHIRT-1"));
    }

    @Test
    void removeWithNullSkuIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Cart().removeCart(null));
    }

    // ---------- quantityOf / totalItems ----------

    // Missing SKU gives 0, not a NullPointerException.
    @Test
    void quantityOfMissingSkuIsZero() {
        assertEquals(0, new Cart().quantityOf("NOPE"));
    }

    @Test
    void totalItemsAddsQuantitiesAcrossSkus() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 5);
        cart.addCart("MUG-7", 1);
        assertEquals(6, cart.totalItems());
    }

    // ---------- getItems ----------

    @Test
    void returnedItemsCannotBeChangedFromOutside() {
        Cart cart = new Cart();
        cart.addCart("SHIRT-1", 1);
        assertThrows(UnsupportedOperationException.class, () -> cart.getItems().put("HACK", 99));
        assertEquals(0, cart.quantityOf("HACK"));
    }
}

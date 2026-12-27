package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

public class OrderTest {

    // Helper: builds a Money from text.
    private Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }

    // Helper: builds an order line (SKU, name, price, quantity).
    private OrderItem item(String sku, String price, int quantity) {
        return new OrderItem(sku, "Item " + sku, money(price), quantity);
    }

    // Tests that total() adds every line total.
    // 2 x 499.00 = 998.00, plus 1 x 999.00 = 999.00, gives 1997.00.
    @Test
    void totalAddsAllLineTotals() {
        Order order = new Order();
        order.addItem(item("SHIRT-1", "499", 2));
        order.addItem(item("JEANS-1", "999", 1));

        assertEquals(money("1997"), order.total());
    }

    // Tests the current rule in total(): an order with no items cannot be totalled
    // and throws a RuntimeException ("Need to add products in Order").
    @Test
    void totalOfEmptyOrderThrows() {
        assertThrows(RuntimeException.class, () -> new Order().total());
    }

    // Tests that addItem stores the item in the order.
    @Test
    void addItemStoresTheItem() {
        Order order = new Order();
        OrderItem shirt = item("SHIRT-1", "499", 1);

        order.addItem(shirt);

        assertEquals(1, order.getOrderItems().size());
        assertEquals(shirt, order.getOrderItems().get(0));
    }

    // Tests that adding null is refused instead of storing a broken line.
    @Test
    void addNullItemIsRejected() {
        Order order = new Order();

        assertThrows(IllegalArgumentException.class, () -> order.addItem(null));
    }

    // Tests the rule in addItem: an item whose SKU is "UNKNOWN" is refused.
    @Test
    void addItemWithUnknownSkuIsRejected() {
        Order order = new Order();

        assertThrows(IllegalArgumentException.class, () -> order.addItem(item("UNKNOWN", "499", 1)));
    }

    // Tests that a brand new order starts UNFULFILLED (nothing packed yet).
    @Test
    void newOrderStartsUnfulfilled() {
        assertEquals(FulfilmentStatus.UNFULFILLED, new Order().getStatus());
    }

    // Tests that an allowed move (UNFULFILLED -> PACKED) changes the order's status.
    @Test
    void allowedMoveChangesStatus() {
        Order order = new Order();

        order.moveTo(FulfilmentStatus.PACKED);

        assertEquals(FulfilmentStatus.PACKED, order.getStatus());
    }

    // Tests that an order can walk the whole happy path, one allowed step at a time:
    // UNFULFILLED -> PACKED -> IN_TRANSIT -> DELIVERED.
    @Test
    void orderCanMoveThroughTheWholeHappyPath() {
        Order order = new Order();

        order.moveTo(FulfilmentStatus.PACKED);
        order.moveTo(FulfilmentStatus.IN_TRANSIT);
        order.moveTo(FulfilmentStatus.DELIVERED);

        assertEquals(FulfilmentStatus.DELIVERED, order.getStatus());
    }

    // Tests that an illegal move (UNFULFILLED -> DELIVERED, skipping steps)
    // throws our custom exception.
    @Test
    void illegalMoveThrowsInvalidStatusTransitionException() {
        Order order = new Order();

        assertThrows(InvalidStatusTransitionException.class,
                () -> order.moveTo(FulfilmentStatus.DELIVERED));
    }

    // Tests that after a refused move the status is still the old one (nothing half-changed).
    @Test
    void statusIsUnchangedAfterIllegalMove() {
        Order order = new Order();

        try {
            order.moveTo(FulfilmentStatus.DELIVERED);
        } catch (InvalidStatusTransitionException expected) {
            // the move is refused, which is what we want
        }

        assertEquals(FulfilmentStatus.UNFULFILLED, order.getStatus());
    }

    // Tests that a finished order cannot be moved back (DELIVERED -> IN_TRANSIT).
    @Test
    void deliveredOrderCannotMoveBack() {
        Order order = new Order();
        order.moveTo(FulfilmentStatus.IN_TRANSIT);
        order.moveTo(FulfilmentStatus.DELIVERED);

        assertThrows(InvalidStatusTransitionException.class,
                () -> order.moveTo(FulfilmentStatus.IN_TRANSIT));
    }

    // Tests that the error message names both statuses, so logs explain the problem.
    @Test
    void illegalMoveMessageNamesBothStatuses() {
        Order order = new Order();

        InvalidStatusTransitionException e = assertThrows(InvalidStatusTransitionException.class,
                () -> order.moveTo(FulfilmentStatus.DELIVERED));

        assertEquals("Cannot move from UNFULFILLED to DELIVERED", e.getMessage());
    }

    // Tests that moving to null is refused with a clear error, not a NullPointerException.
    @Test
    void moveToNullIsRejected() {
        Order order = new Order();

        assertThrows(IllegalArgumentException.class, () -> order.moveTo(null));
    }

    // Tests that findItem returns the line with the matching SKU.
    @Test
    void findItemReturnsMatchingLine() {
        Order order = new Order();
        order.addItem(item("SHIRT-1", "499", 2));
        order.addItem(item("JEANS-1", "999", 1));

        Optional<OrderItem> found = order.findItem("JEANS-1");

        assertTrue(found.isPresent());
        assertEquals("JEANS-1", found.get().getSku());
    }

    // Tests that findItem returns an empty Optional (not null) when the SKU is not in the order.
    @Test
    void findItemReturnsEmptyForUnknownSku() {
        Order order = new Order();
        order.addItem(item("SHIRT-1", "499", 2));

        assertFalse(order.findItem("NOT-IN-ORDER").isPresent());
    }

    // Tests that findItem on an empty order is also just empty.
    @Test
    void findItemOnEmptyOrderIsEmpty() {
        assertTrue(new Order().findItem("SHIRT-1").isEmpty());
    }

    // Tests that the list given to callers is read-only, so nobody can change the
    // order's items from outside by calling add() on the returned list.
    @Test
    void itemsListCannotBeChangedFromOutside() {
        Order order = new Order();

        assertThrows(UnsupportedOperationException.class,
                () -> order.getOrderItems().add(item("SHIRT-1", "499", 1)));
    }

    // Tests that our custom exception keeps its message and is a RuntimeException.
    @Test
    void invalidStatusTransitionExceptionKeepsItsMessage() {
        InvalidStatusTransitionException e =
                new InvalidStatusTransitionException("Cannot move from DELIVERED to PACKED");

        assertEquals("Cannot move from DELIVERED to PACKED", e.getMessage());
        assertTrue(e instanceof RuntimeException);
    }

    // ---------- totalAfter (Strategy pattern) ----------

    // Order is 2 x 499 + 1 x 999 = 1997.00. 10% off = 1797.30.
    @Test
    void totalAfterAppliesAPercentageDiscount() {
        Order order = new Order();
        order.addItem(item("SHIRT-1", "499", 2));
        order.addItem(item("JEANS-1", "999", 1));

        assertEquals(money("1797.30"), order.totalAfter(new PercentageDiscount(new BigDecimal("10"))));
    }

    // Same method, a different policy class: 1997.00 - 150 = 1847.00.
    @Test
    void totalAfterAppliesAFlatDiscount() {
        Order order = new Order();
        order.addItem(item("SHIRT-1", "499", 2));
        order.addItem(item("JEANS-1", "999", 1));

        assertEquals(money("1847"), order.totalAfter(new FlatDiscount(new BigDecimal("150"))));
    }

    @Test
    void totalAfterWithNullPolicyIsRejected() {
        Order order = new Order();
        order.addItem(item("SHIRT-1", "499", 1));
        assertThrows(IllegalArgumentException.class, () -> order.totalAfter(null));
    }

    // totalAfter does not change the order itself.
    @Test
    void totalAfterDoesNotChangeTheOrderTotal() {
        Order order = new Order();
        order.addItem(item("SHIRT-1", "499", 2));
        order.totalAfter(new PercentageDiscount(new BigDecimal("50")));
        assertEquals(money("998"), order.total());
    }

    // ---------- itemsSortedByTotal (Comparator) ----------

    // Totals: A = 100, B = 300, C = 200. Biggest first: B, C, A.
    @Test
    void itemsAreSortedByLineTotalBiggestFirst() {
        Order order = new Order();
        order.addItem(new OrderItem("A", "Alpha", money("100"), 1));
        order.addItem(new OrderItem("B", "Beta", money("300"), 1));
        order.addItem(new OrderItem("C", "Gamma", money("200"), 1));

        var sorted = order.itemsSortedByTotal();

        assertEquals("B", sorted.get(0).getSku());
        assertEquals("C", sorted.get(1).getSku());
        assertEquals("A", sorted.get(2).getSku());
    }

    // Line total counts quantity: 3 x 100 = 300 beats 1 x 250 = 250.
    @Test
    void sortingUsesQuantityTimesPrice() {
        Order order = new Order();
        order.addItem(new OrderItem("CHEAP", "Cheap but many", money("100"), 3));
        order.addItem(new OrderItem("PRICY", "Pricy but one", money("250"), 1));

        assertEquals("CHEAP", order.itemsSortedByTotal().get(0).getSku());
    }

    // Tie on total (both 200): the name decides, A to Z. Only the FIRST rule is reversed.
    @Test
    void equalTotalsAreSortedByNameAToZ() {
        Order order = new Order();
        order.addItem(new OrderItem("Z", "Zebra", money("200"), 1));
        order.addItem(new OrderItem("A", "Apple", money("200"), 1));
        order.addItem(new OrderItem("M", "Mango", money("200"), 1));

        var sorted = order.itemsSortedByTotal();

        assertEquals("Apple", sorted.get(0).getName());
        assertEquals("Mango", sorted.get(1).getName());
        assertEquals("Zebra", sorted.get(2).getName());
    }

    @Test
    void sortingAnEmptyOrderGivesAnEmptyList() {
        assertTrue(new Order().itemsSortedByTotal().isEmpty());
    }

    // Sorting returns a new list; the order's own list keeps the insertion order.
    @Test
    void sortingDoesNotChangeTheOriginalOrder() {
        Order order = new Order();
        order.addItem(new OrderItem("A", "Alpha", money("100"), 1));
        order.addItem(new OrderItem("B", "Beta", money("300"), 1));

        order.itemsSortedByTotal();

        assertEquals("A", order.getOrderItems().get(0).getSku());
        assertEquals("B", order.getOrderItems().get(1).getSku());
    }
}

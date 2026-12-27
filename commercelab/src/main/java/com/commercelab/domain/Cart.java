package com.commercelab.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class Cart {

    // SKU -> quantity. Only the SKU and quantity are stored, not the price:
    // the real price is fixed later, when the order is created (snapshot).
    private final Map<String, Integer> items = new LinkedHashMap<>();

    private void checkSku(String sku) {
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("sku must not be null or blank");
        }
    }

    private void checkAddQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must not be less than 1");
        }
    }

    
    public void addCart(String sku, int quantity) {
        checkSku(sku);
        checkAddQuantity(quantity);

        items.merge(sku, quantity, Integer::sum);
    }

    
    public void setQuantity(String sku, int quantity) {
        checkSku(sku);
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity must not be negative");
        }

        if (quantity == 0) {
            items.remove(sku);
        }else{
            items.put(sku, quantity);
        }
    }

    // Removing a SKU that is not in the cart does nothing.
    public void removeCart(String sku) {
        checkSku(sku);
        items.remove(sku);
    }

    public int quantityOf(String sku) {
        return items.getOrDefault(sku, 0);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int totalItems() {
        return items.values().stream()
                .mapToInt(Integer::intValue)
                .sum();
    }

    public Map<String, Integer> getItems() {
        return Collections.unmodifiableMap(items);
    }
}

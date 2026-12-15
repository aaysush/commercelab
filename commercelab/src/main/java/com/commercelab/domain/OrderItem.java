package com.commercelab.domain;

import java.math.BigDecimal;

public class OrderItem {
    

    private final String sku;
    private final String name;
    private final Money unitPrice;
    private final int quantity;

    public OrderItem(String sku,String name,Money unitPrice, int quantity){

        if (sku == null || sku.isBlank()) {
        throw new IllegalArgumentException("SKU must not be null or blank");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name must not be null or blank");
        }

        if (unitPrice == null) {
            throw new IllegalArgumentException("Price must not be null");
        }

        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must not more than 0");
        }

        this.sku = sku;
        this.name = name;
        this.unitPrice = unitPrice;
        this.quantity = quantity;

    }

    public String getSku(){return sku;}
    public String getName(){return name;}
    public Money getUnitPrice(){return unitPrice;}
    public int getQuantity(){return quantity;}

    public Money lineTotal(){
        //int a = quantity * m.getAmount()
        return new Money((new BigDecimal(quantity)).multiply(unitPrice.getAmount())); 
    }

    public static OrderItem snapshot(Product product, int quantity){

        if (product== null){throw new IllegalArgumentException("Product cant be null");}

        return new OrderItem(product.getSku(), product.getName(), product.getPrice(), quantity);

    } 

}

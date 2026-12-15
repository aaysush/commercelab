package com.commercelab.domain;

import java.util.Objects;
public class Product {
    
    private final String sku;
    private final String name;
    private final Money price;

    public Product(String sku, String name, Money price) {

    if (sku == null || sku.isBlank()) {
        throw new IllegalArgumentException("SKU must not be null or blank");
    }

    if (name == null || name.isBlank()) {
        throw new IllegalArgumentException("Name must not be null or blank");
    }

    if (price == null) {
        throw new IllegalArgumentException("Price must not be null");
    }

    this.sku = sku;
    this.name = name;
    this.price = price;
}


    public Money getPrice(){
        return price;
    } 

    public String getName(){
        return name;
    } 

    public String getSku(){
    return sku;
    }

    @Override
    public boolean equals(Object o){
        if (this == o){return true;}

        if (o==null|| this.getClass()!= o.getClass()){
            return false;
        }

        Product oth = (Product) o;
        return Objects.equals(this.sku , oth.sku);

    }

    
@Override
public int hashCode() {
    return Objects.hash(this.sku);
}

@Override
public String toString() {
    return "Product{sku=" + sku + ", name=" + name + "}";
}
}

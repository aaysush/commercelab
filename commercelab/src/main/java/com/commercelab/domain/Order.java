package com.commercelab.domain;
import java.math.BigDecimal;
import java.util.*;


public class Order {

    private final List<OrderItem> items = new ArrayList<>();
    private FulfilmentStatus status = FulfilmentStatus.UNFULFILLED;

    public void addItem(OrderItem item){

        if (item== null || "UNKNOWN".equals(item.getSku())){
            throw new IllegalArgumentException("Order item must not be null or have SKU UNKNOWN");
        }
        this.items.add(item);  //items.add(item)
    }

    public List<OrderItem> getOrderItems(){

        return Collections.unmodifiableList(items);
    }

    public Optional<OrderItem> findItem(String sku){

        return items.stream()
        .filter(filteredone ->filteredone.getSku().equals(sku) )
        .findFirst();

    }

    public Money total(){

        Money value = items.stream()
        .map(item -> item.lineTotal())
        .reduce(new Money(BigDecimal.ZERO),Money::add);

        if ((value.getAmount()).compareTo(BigDecimal.ZERO) >0    ){
            return value;
        }else{
            throw new RuntimeException("Need to add products in Order");
        }
    }

    public FulfilmentStatus getStatus(){
        return status;   // this.status
    }

    public void moveTo(FulfilmentStatus next){
        
        if (next == null){
            throw new IllegalArgumentException("The status cant be null");
        }

        if((this.getStatus()).canMoveTo(next)){
            this.status = next;

        }else{
            throw new InvalidStatusTransitionException("Cannot move from " + status + " to " + next);
        }
    }

    public Money totalAfter(DiscountPolicy policy) {
        
        if (policy == null){
            throw new IllegalArgumentException("policy is null");
        }

        return policy.apply(total());
}

    public List<OrderItem> itemsSortedByTotal(){

        return 
        this.items.stream()
        .sorted(
            Comparator.<OrderItem,BigDecimal>comparing(item -> item.lineTotal().getAmount())
            .reversed()
            .thenComparing(OrderItem::getName)
               )
        .toList();


    }


}

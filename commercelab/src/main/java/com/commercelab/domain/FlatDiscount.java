package com.commercelab.domain;
import java.math.BigDecimal;


public class FlatDiscount implements DiscountPolicy  {

    BigDecimal flatdiscount ;

    //percentage is given by the constrructor 
    public FlatDiscount (BigDecimal flatdiscount){

        
        if (flatdiscount == null){
            throw new IllegalArgumentException("percecnt cannot be null");
        }
        if (flatdiscount.compareTo(BigDecimal.ZERO) < 0){
            throw new IllegalArgumentException("percecnt cannot be negative");
        }

        this.flatdiscount = flatdiscount;

    }
    
    // now this is for applying 
    @Override
    public Money apply(Money initialAmount){

        if (initialAmount == null ){
            throw new IllegalArgumentException("initailamount cannot be null");
        }

        if (initialAmount.getAmount().compareTo(flatdiscount) <= 0){
            return new Money(BigDecimal.ZERO);
        }

        return new Money(initialAmount.getAmount().subtract(flatdiscount));
    }


}




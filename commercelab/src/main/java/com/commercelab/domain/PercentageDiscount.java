package com.commercelab.domain;

import java.math.BigDecimal;

public class PercentageDiscount implements DiscountPolicy  {

    BigDecimal percent ;

    //percentage is given by the constrructor 
    public PercentageDiscount (BigDecimal percent){

        if (percent == null){
            throw new IllegalArgumentException("percecnt cannot be null");
        }
        if (percent.compareTo(BigDecimal.ZERO) < 0 || percent.compareTo(BigDecimal.valueOf(100)) > 0){
            throw new IllegalArgumentException("percecnt should be between 0 to 100");
        }
        this.percent = percent.divide(new BigDecimal(100));
    }
    
    // now this is for applying 
    @Override
    public Money apply(Money initialAmount){

        if (initialAmount == null){
            throw new IllegalArgumentException("initailamount cannot be null");
        }

        BigDecimal amountToRemove = initialAmount.getAmount().multiply(percent);

        return new Money(initialAmount.getAmount().subtract(amountToRemove));
    }


}

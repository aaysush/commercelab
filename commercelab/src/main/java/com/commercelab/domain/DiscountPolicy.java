package com.commercelab.domain;

public interface DiscountPolicy {

    Money apply(Money initial);
    
}

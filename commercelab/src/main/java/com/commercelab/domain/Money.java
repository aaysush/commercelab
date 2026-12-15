package com.commercelab.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class Money {

    private final BigDecimal amount;

    public Money(BigDecimal incAmount) {

        if (incAmount == null || incAmount.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException("Amount must not be null or negative");
        }
        this.amount = incAmount.setScale(2, RoundingMode.HALF_UP);

    }

    public Money add(Money other) {

        if (other == null) {
            throw new IllegalArgumentException("The value of other is null");
        }
        return new Money(this.amount.add(other.amount));

    }

    public Money multiply(int quantity) {

        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cant be Negative");
        }
        return new Money(this.amount.multiply(BigDecimal.valueOf(quantity)));
    }

    public Money subtract(Money other){
        if (other== null) {
            throw new IllegalArgumentException("Money cant be Null");
        }
        else if(this.getAmount().compareTo(other.getAmount())< 0){
            throw new IllegalArgumentException("Value of money is more than available balance");

        }
        else{
            return new Money(this.getAmount().subtract(other.getAmount()));
        }
    }

    public boolean isGreaterThan(Money other) {
        if (other == null) {
            throw new IllegalArgumentException("Money cant be Null");
        }
        // compareTo returns a positive number when this amount is bigger than the other.
        return this.amount.compareTo(other.amount) > 0;
    }

    @Override
    public boolean equals(Object other){
        if (this == other){
            return true;
        }
        if (other == null || this.getClass() != other.getClass()){
            return false;
        }
        else{
            Money another = (Money) other;

            return this.getAmount().equals(another.getAmount());

        }
    }

    public BigDecimal getAmount() {
        return this.amount;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.getAmount());
    }

    @Override
    public String toString() {
        return "Money{amount= " + getAmount() + "}";
    }


    }

package com.commercelab.domain;

public record Address(String line1,String city,String state,String pincode){
    
    public Address{
        if (line1 == null || line1.isBlank()) {
            throw new IllegalArgumentException("line1 must not be null or blank");
        }
        if (city == null || city.isBlank() ) {
            throw new IllegalArgumentException("city must not be null or blank");
        }
        if (state == null || state.isBlank()) {
            throw new IllegalArgumentException("state must not be null or blank");
        }
        if (pincode == null || pincode.isBlank() || !pincode.matches("\\d{6}")) {
            throw new IllegalArgumentException("pincode must be exactly 6 digits");
        }

    }
}

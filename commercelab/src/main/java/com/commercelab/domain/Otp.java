package com.commercelab.domain;

import java.security.SecureRandom;

public class Otp {
    
    private static final SecureRandom random = new SecureRandom();

    public String generateOtp(){
        return String.format("%06d", random.nextInt(1_000_000));
    }
    
}



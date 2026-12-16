package com.commercelab.domain;

import java.math.BigDecimal;


public class Payment {

    private final Money amount;
    private final String idempotencyKey;
    private PaymentStatus status = PaymentStatus.INITIATED;
    private int attempts = 0;
    private String otp;

    private static final int MAX_ATTEMPTS = 3;

    public Payment(Money amount, String idempotencyKey){

        if (amount == null){
            throw new IllegalArgumentException("Amount must not be null");
        }

        if (!amount.isGreaterThan(new Money(BigDecimal.ZERO))){
            throw new IllegalArgumentException("Amount must be greater than zero");
        }

        if (idempotencyKey == null || idempotencyKey.isBlank()){
            throw new IllegalArgumentException("Idempotency key must not be null or blank");
        }

        this.amount = amount;
        this.idempotencyKey = idempotencyKey;
    }

    public Money getAmount(){
        return amount;
    }

    public String getIdempotencyKey(){
        return idempotencyKey;
    }

    public PaymentStatus getStatus(){
        return status;
    }

    public int getAttempts(){
        return attempts;
    }

    public void moveTo(PaymentStatus next){

        if (next == null){
            throw new IllegalArgumentException("The status cant be null");
        }

        if (status.canMoveTo(next)){
            this.status = next;
        } else {
            throw new InvalidStatusTransitionException("Cannot move from " + status + " to " + next);
        }
    }

    // The real One : generates a random OTP and sends it in one step.
    public void sendOtp(){
        sendOtp(new Otp().generateOtp());
    }

    // For testing : No "public": only classes in this package (our tests) can choose the code themselves.
    void sendOtp(String otp){

        if (otp == null || otp.isBlank()){
            throw new IllegalArgumentException("Otp must not be null or blank");
        }

        // moveTo runs first: if the payment is not INITIATED it throws before we store the code
        this.moveTo(PaymentStatus.OTP_PENDING);
        this.otp = otp;

    }

    public boolean verifyOtp(String userinputOTP){

        

        if (this.status != PaymentStatus.OTP_PENDING){
            throw new InvalidStatusTransitionException("Invalid transition");
        }

        if (userinputOTP == null || !(this.otp.equals(userinputOTP))){
            this.attempts = this.attempts + 1;

            if (this.attempts == MAX_ATTEMPTS){
                this.moveTo(PaymentStatus.FAILED);
            }

            return false;
        }

        this.moveTo(PaymentStatus.SUCCESS);
        return true;
        
    }

}

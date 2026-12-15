package com.commercelab.domain;

public enum PaymentStatus {
    INITIATED, OTP_PENDING, SUCCESS, FAILED;

    public boolean canMoveTo(PaymentStatus next){

        return switch(this){    //this is the cuurent status
            case INITIATED       -> next == OTP_PENDING || next == FAILED;
            case OTP_PENDING     -> next == SUCCESS || next == FAILED;
            case SUCCESS, FAILED -> false;
        };

        
    }

}

package com.commercelab.domain;

public enum FulfilmentStatus {
    UNFULFILLED,PACKED,IN_TRANSIT,DELIVERED,CANCELLED;

    public boolean canMoveTo(FulfilmentStatus next){

        return switch (this) {
            case UNFULFILLED          -> next == PACKED || next == IN_TRANSIT || next == CANCELLED;
            case PACKED               -> next == IN_TRANSIT || next == CANCELLED;
            case IN_TRANSIT           -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
                
        };
    }
}

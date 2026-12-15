package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FulfilmentStatusTest {

    @Test
    void unfulfilledCanMoveToPacked() {
        assertTrue(FulfilmentStatus.UNFULFILLED.canMoveTo(FulfilmentStatus.PACKED));
    }

    @Test
    void packedOrderCanBeCancelled() {
        assertTrue(FulfilmentStatus.PACKED.canMoveTo(FulfilmentStatus.CANCELLED));
    }

    @Test
    void orderInTransitCannotBeCancelled() {
        assertFalse(FulfilmentStatus.IN_TRANSIT.canMoveTo(FulfilmentStatus.CANCELLED));
    }

    @Test
    void deliveredOrderCannotGoBackToInTransit() {
        assertFalse(FulfilmentStatus.DELIVERED.canMoveTo(FulfilmentStatus.IN_TRANSIT));
    }
}

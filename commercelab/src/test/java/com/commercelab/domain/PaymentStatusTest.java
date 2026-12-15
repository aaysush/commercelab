package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PaymentStatusTest {

    @Test
    void initiatedCanMoveToOtpPending() {
        assertTrue(PaymentStatus.INITIATED.canMoveTo(PaymentStatus.OTP_PENDING));
    }

    @Test
    void initiatedCannotSkipOtpAndSucceed() {
        assertFalse(PaymentStatus.INITIATED.canMoveTo(PaymentStatus.SUCCESS));
    }

    @Test
    void otpPendingCanMoveToSuccess() {
        assertTrue(PaymentStatus.OTP_PENDING.canMoveTo(PaymentStatus.SUCCESS));
    }

    @Test
    void successPaymentCannotBecomeFailed() {
        assertFalse(PaymentStatus.SUCCESS.canMoveTo(PaymentStatus.FAILED));
    }

    @Test
    void failedPaymentCannotRecover() {
        assertFalse(PaymentStatus.FAILED.canMoveTo(PaymentStatus.OTP_PENDING));
    }
}

package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class PaymentTest {

    // Helper: builds a Money from text.
    private Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }

    // Helper: a valid payment, so tests only spell out what they are testing.
    private Payment payment() {
        return new Payment(money("998"), "pay-1001");
    }

    // Tests that a new payment starts INITIATED with 0 attempts.
    @Test
    void newPaymentStartsInitiatedWithNoAttempts() {
        Payment payment = payment();

        assertEquals(PaymentStatus.INITIATED, payment.getStatus());
        assertEquals(0, payment.getAttempts());
    }

    // Tests that the constructor stores the amount and the idempotency key.
    @Test
    void constructorStoresAmountAndKey() {
        Payment payment = payment();

        assertEquals(money("998"), payment.getAmount());
        assertEquals("pay-1001", payment.getIdempotencyKey());
    }

    // Tests that a missing amount is refused.
    @Test
    void nullAmountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Payment(null, "pay-1001"));
    }

    // Tests that an amount of 0.00 is refused (paying nothing makes no sense).
    @Test
    void zeroAmountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Payment(money("0"), "pay-1001"));
    }

    // Tests that a null idempotency key is refused.
    @Test
    void nullKeyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Payment(money("998"), null));
    }

    // Tests that a blank idempotency key is refused.
    @Test
    void blankKeyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Payment(money("998"), "   "));
    }

    // Helper: a payment that has already been sent the OTP "482913".
    private Payment paymentWithOtp() {
        Payment payment = payment();
        payment.sendOtp("482913");
        return payment;
    }

    // Tests that sending the OTP moves the payment to OTP_PENDING.
    @Test
    void sendOtpMovesToOtpPending() {
        assertEquals(PaymentStatus.OTP_PENDING, paymentWithOtp().getStatus());
    }

    // Tests the real no-argument sendOtp(): it generates a code itself and moves to OTP_PENDING.
    @Test
    void sendOtpWithoutArgumentGeneratesCodeAndMovesToOtpPending() {
        Payment payment = payment();

        payment.sendOtp();

        assertEquals(PaymentStatus.OTP_PENDING, payment.getStatus());
    }

    // Tests that a null OTP is refused when sending.
    @Test
    void sendNullOtpIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> payment().sendOtp(null));
    }

    // Tests that a blank OTP is refused when sending.
    @Test
    void sendBlankOtpIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> payment().sendOtp("  "));
    }

    // Tests that an OTP cannot be sent twice (the payment is no longer INITIATED).
    @Test
    void sendOtpTwiceIsRejected() {
        Payment payment = paymentWithOtp();

        assertThrows(InvalidStatusTransitionException.class, () -> payment.sendOtp("111111"));
    }

    // Tests that the correct OTP returns true and the payment becomes SUCCESS.
    @Test
    void correctOtpSucceeds() {
        Payment payment = paymentWithOtp();

        assertTrue(payment.verifyOtp("482913"));
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
    }

    // Tests that a wrong OTP returns false, counts one attempt, and the payment stays OTP_PENDING.
    @Test
    void wrongOtpReturnsFalseAndCountsAnAttempt() {
        Payment payment = paymentWithOtp();

        assertFalse(payment.verifyOtp("000000"));
        assertEquals(1, payment.getAttempts());
        assertEquals(PaymentStatus.OTP_PENDING, payment.getStatus());
    }

    // Tests that a null entry counts as a wrong attempt and does not crash.
    @Test
    void nullEntryCountsAsWrongAttempt() {
        Payment payment = paymentWithOtp();

        assertFalse(payment.verifyOtp(null));
        assertEquals(1, payment.getAttempts());
    }

    // Tests that the customer can retry: two wrong codes, then the right one still succeeds.
    @Test
    void correctOtpAfterTwoWrongAttemptsStillSucceeds() {
        Payment payment = paymentWithOtp();

        payment.verifyOtp("111111");
        payment.verifyOtp("222222");

        assertTrue(payment.verifyOtp("482913"));
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
    }

    // Tests the lock-out: the 3rd wrong code makes the payment FAILED immediately.
    @Test
    void thirdWrongOtpFailsThePayment() {
        Payment payment = paymentWithOtp();

        payment.verifyOtp("111111");
        payment.verifyOtp("222222");
        assertFalse(payment.verifyOtp("333333"));

        assertEquals(3, payment.getAttempts());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
    }

    // Tests that after lock-out even the CORRECT code is refused, otherwise the limit means nothing.
    @Test
    void correctOtpIsRefusedAfterLockout() {
        Payment payment = paymentWithOtp();
        payment.verifyOtp("111111");
        payment.verifyOtp("222222");
        payment.verifyOtp("333333");

        assertThrows(InvalidStatusTransitionException.class, () -> payment.verifyOtp("482913"));
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
    }

    // Tests that verifying before an OTP was sent (still INITIATED) is refused.
    @Test
    void verifyBeforeSendingOtpIsRejected() {
        assertThrows(InvalidStatusTransitionException.class, () -> payment().verifyOtp("482913"));
    }

    // Tests that a payment that already succeeded cannot be verified again.
    @Test
    void verifyAfterSuccessIsRejected() {
        Payment payment = paymentWithOtp();
        payment.verifyOtp("482913");

        assertThrows(InvalidStatusTransitionException.class, () -> payment.verifyOtp("482913"));
    }

    // Tests that an allowed move (INITIATED -> OTP_PENDING) changes the status.
    @Test
    void allowedMoveChangesStatus() {
        Payment payment = payment();

        payment.moveTo(PaymentStatus.OTP_PENDING);

        assertEquals(PaymentStatus.OTP_PENDING, payment.getStatus());
    }

    // Tests the happy path: INITIATED -> OTP_PENDING -> SUCCESS.
    @Test
    void paymentCanMoveThroughTheHappyPath() {
        Payment payment = payment();

        payment.moveTo(PaymentStatus.OTP_PENDING);
        payment.moveTo(PaymentStatus.SUCCESS);

        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
    }

    // Tests that an illegal move (INITIATED -> SUCCESS, skipping the OTP) throws our custom exception.
    @Test
    void illegalMoveThrowsInvalidStatusTransitionException() {
        Payment payment = payment();

        assertThrows(InvalidStatusTransitionException.class,
                () -> payment.moveTo(PaymentStatus.SUCCESS));
    }

    // Tests that after a refused move the status is still the old one.
    @Test
    void statusIsUnchangedAfterIllegalMove() {
        Payment payment = payment();

        try {
            payment.moveTo(PaymentStatus.SUCCESS);
        } catch (InvalidStatusTransitionException expected) {
            // refused, which is what we want
        }

        assertEquals(PaymentStatus.INITIATED, payment.getStatus());
    }

    // Tests that a finished payment cannot change: SUCCESS -> FAILED is refused.
    @Test
    void successfulPaymentCannotBecomeFailed() {
        Payment payment = payment();
        payment.moveTo(PaymentStatus.OTP_PENDING);
        payment.moveTo(PaymentStatus.SUCCESS);

        assertThrows(InvalidStatusTransitionException.class,
                () -> payment.moveTo(PaymentStatus.FAILED));
    }

    // Tests that the error message names both statuses.
    @Test
    void illegalMoveMessageNamesBothStatuses() {
        Payment payment = payment();

        InvalidStatusTransitionException e = assertThrows(InvalidStatusTransitionException.class,
                () -> payment.moveTo(PaymentStatus.SUCCESS));

        assertEquals("Cannot move from INITIATED to SUCCESS", e.getMessage());
    }

    // Tests that moving to null is refused with a clear error.
    @Test
    void moveToNullIsRejected() {
        Payment payment = payment();

        assertThrows(IllegalArgumentException.class, () -> payment.moveTo(null));
    }
}

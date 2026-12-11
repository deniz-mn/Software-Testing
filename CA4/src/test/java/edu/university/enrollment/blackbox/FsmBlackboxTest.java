package edu.university.enrollment.blackbox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.CancelResult;
import edu.university.enrollment.CourseEnrollment.PaymentResult;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.CourseEnrollment.Status;
import edu.university.enrollment.Participant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * State-based black-box tests covering 100% of CourseEnrollment FSM transitions
 * (including illegal/ignored transitions) and 3 critical Transition-Pair scenarios.
 */
class FsmBlackboxTest {

    private static Participant valid(String id) {
        return new Participant(id, 25, 0, false, true);
    }

    @Test
    void fsmCoversNotRecordedAndRejectedStatesIncludingIllegalTransitions() {
        CourseEnrollment enrollment = new CourseEnrollment(1, 200L, false);

        // NOT_RECORDED transitions
        assertNull(enrollment.getStatus("missing"));
        assertNull(enrollment.getStatus(null));
        assertEquals(0, enrollment.getFailedAttempts("missing"));
        assertEquals(0L, enrollment.getLockedUntil("missing"));
        assertThrows(IllegalArgumentException.class, () -> enrollment.getPayableAmount("missing"));
        assertEquals(PaymentResult.NOT_PAYABLE, enrollment.pay("missing", true, 1L));
        assertEquals(PaymentResult.NOT_PAYABLE, enrollment.pay(null, true, 1L));
        assertEquals(CancelResult.NOT_CANCELLABLE, enrollment.cancel("missing"));
        assertEquals(CancelResult.NOT_CANCELLABLE, enrollment.cancel(null));

        // NOT_RECORDED -> REJECTED
        assertEquals(RegistrationResult.REJECTED,
                enrollment.register(new Participant("bad", 15, 0, false, true), 1L));
        assertEquals(Status.REJECTED, enrollment.getStatus("bad"));

        // Illegal/self-loop transitions from REJECTED
        assertEquals(RegistrationResult.ALREADY_PROCESSED, enrollment.register(valid("bad"), 2L));
        assertEquals(PaymentResult.NOT_PAYABLE, enrollment.pay("bad", true, 2L));
        assertEquals(CancelResult.NOT_CANCELLABLE, enrollment.cancel("bad"));
        assertEquals(Status.REJECTED, enrollment.getStatus("bad"));
    }

    @Test
    void fsmCoversPendingPaymentWaitlistedEnrolledLockedAndCancelledTransitions() {
        CourseEnrollment enrollment = new CourseEnrollment(1, 300L, false);

        // NOT_RECORDED -> PENDING_PAYMENT
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, enrollment.register(valid("p1"), 0L));
        assertEquals(RegistrationResult.ALREADY_PROCESSED, enrollment.register(valid("p1"), 1L));

        // NOT_RECORDED -> WAITLISTED
        assertEquals(RegistrationResult.WAITLISTED, enrollment.register(valid("p2"), 1L));
        assertEquals(RegistrationResult.WAITLISTED, enrollment.register(valid("p3"), 2L));
        assertEquals(RegistrationResult.ALREADY_PROCESSED, enrollment.register(valid("p2"), 3L));
        assertEquals(PaymentResult.NOT_PAYABLE, enrollment.pay("p2", true, 3L));

        // WAITLISTED -> CANCELLED
        assertEquals(CancelResult.CANCELLED, enrollment.cancel("p2"));
        assertEquals(Status.CANCELLED, enrollment.getStatus("p2"));
        assertEquals(List.of("p3"), enrollment.getWaitlistSnapshot());

        // Illegal/self-loop transitions from CANCELLED
        assertEquals(RegistrationResult.ALREADY_PROCESSED, enrollment.register(valid("p2"), 4L));
        assertEquals(PaymentResult.NOT_PAYABLE, enrollment.pay("p2", true, 4L));
        assertEquals(CancelResult.NOT_CANCELLABLE, enrollment.cancel("p2"));

        // PENDING_PAYMENT -> PENDING_PAYMENT (fail 1,2) -> LOCKED (fail 3)
        assertEquals(PaymentResult.FAILED, enrollment.pay("p1", false, 5L));
        assertEquals(PaymentResult.FAILED, enrollment.pay("p1", false, 6L));
        assertEquals(PaymentResult.LOCKED, enrollment.pay("p1", false, 7L)); // lockedUntil = 22

        // Illegal/self-loop transitions from LOCKED
        assertEquals(RegistrationResult.ALREADY_PROCESSED, enrollment.register(valid("p1"), 8L));
        assertEquals(PaymentResult.LOCKED, enrollment.pay("p1", true, 21L));
        assertEquals(CancelResult.NOT_CANCELLABLE, enrollment.cancel("p1"));

        // LOCKED -> ENROLLED on unlock + accept
        assertEquals(PaymentResult.PAID, enrollment.pay("p1", true, 22L));
        assertEquals(Status.ENROLLED, enrollment.getStatus("p1"));

        // Illegal transitions from ENROLLED
        assertEquals(RegistrationResult.ALREADY_PROCESSED, enrollment.register(valid("p1"), 23L));
        assertEquals(PaymentResult.NOT_PAYABLE, enrollment.pay("p1", true, 23L));

        // ENROLLED -> CANCELLED (REFUNDED) triggers promoteNextWaitlisted for p3
        assertEquals(CancelResult.REFUNDED, enrollment.cancel("p1"));
        assertEquals(Status.CANCELLED, enrollment.getStatus("p1"));
        assertEquals(Status.PENDING_PAYMENT, enrollment.getStatus("p3"));
    }

    /**
     * Critical Transition-Pair 1:
     * PENDING_PAYMENT --[3 failed pay]--> LOCKED --[failed pay after unlock]--> LOCKED
     * Risk: failedAttempts is NOT reset upon unlock, so a single failure after cooldown
     * immediately re-locks the participant without allowing 3 fresh attempts.
     */
    @Test
    void transitionPair1_PendingToLockedToImmediateRelockOnPostUnlockFailure() {
        CourseEnrollment enrollment = new CourseEnrollment(1, 100L, false);
        enrollment.register(valid("u1"), 0L);

        assertEquals(PaymentResult.FAILED, enrollment.pay("u1", false, 1L));
        assertEquals(PaymentResult.FAILED, enrollment.pay("u1", false, 2L));
        assertEquals(PaymentResult.LOCKED, enrollment.pay("u1", false, 3L)); // lockedUntil = 18

        // At t=18: unlocks (audit UNLOCKED), then payment fails -> failedAttempts=4 >= 3 -> immediate LOCKED until 33
        assertEquals(PaymentResult.LOCKED, enrollment.pay("u1", false, 18L));
        assertEquals(Status.LOCKED, enrollment.getStatus("u1"));
        assertEquals(4, enrollment.getFailedAttempts("u1"));
        assertEquals(33L, enrollment.getLockedUntil("u1"));

        // Verify subsequent successful unlock at t=33 resets failedAttempts
        assertEquals(PaymentResult.PAID, enrollment.pay("u1", true, 33L));
        assertEquals(Status.ENROLLED, enrollment.getStatus("u1"));
        assertEquals(0, enrollment.getFailedAttempts("u1"));
    }

    /**
     * Critical Transition-Pair 2:
     * WAITLISTED --[promoteNextWaitlisted via ENROLLED cancel]--> PENDING_PAYMENT --[cancel]--> CANCELLED
     * Risk: Cancelling a promoted PENDING_PAYMENT participant returns CANCELLED (not REFUNDED)
     * and does NOT auto-promote the next waitlisted participant, yet frees capacity for new register().
     */
    @Test
    void transitionPair2_WaitlistedToPromotedPendingToCancelledDoesNotAutoPromote() {
        CourseEnrollment enrollment = new CourseEnrollment(1, 200L, false);
        enrollment.register(valid("p1"), 0L);
        enrollment.register(valid("p2"), 1L);
        enrollment.register(valid("p3"), 2L);

        assertEquals(PaymentResult.PAID, enrollment.pay("p1", true, 3L));
        assertEquals(CancelResult.REFUNDED, enrollment.cancel("p1"));
        assertEquals(Status.PENDING_PAYMENT, enrollment.getStatus("p2"));
        assertEquals(Status.WAITLISTED, enrollment.getStatus("p3"));

        // p2 cancels before paying -> no auto-promotion of p3, but capacity slot is now free
        assertEquals(CancelResult.CANCELLED, enrollment.cancel("p2"));
        assertEquals(Status.CANCELLED, enrollment.getStatus("p2"));
        assertEquals(Status.WAITLISTED, enrollment.getStatus("p3"));
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, enrollment.register(valid("p4"), 5L));
        assertEquals(Status.PENDING_PAYMENT, enrollment.getStatus("p4"));
    }

    /**
     * Critical Transition-Pair 3:
     * LOCKED --[unlock + pay(true)]--> ENROLLED --[cancel]--> CANCELLED (with empty & non-empty waitlist)
     * Risk: A locked participant occupies active capacity throughout lock/unlock; only after reaching
     * ENROLLED can they cancel with REFUNDED and trigger waitlist promotion (or safely exit on empty waitlist).
     */
    @Test
    void transitionPair3_LockedToEnrolledToRefundWithWaitlistAndEmptyWaitlist() {
        CourseEnrollment enrollment = new CourseEnrollment(1, 400L, false);
        enrollment.register(valid("p1"), 0L);
        enrollment.register(valid("p2"), 1L);

        // Lock p1; verify p1 cannot cancel while LOCKED and still holds the seat
        enrollment.pay("p1", false, 2L);
        enrollment.pay("p1", false, 3L);
        assertEquals(PaymentResult.LOCKED, enrollment.pay("p1", false, 4L)); // lockedUntil = 19
        assertEquals(CancelResult.NOT_CANCELLABLE, enrollment.cancel("p1"));
        assertEquals(Status.WAITLISTED, enrollment.getStatus("p2"));

        // Unlock & pay at 19 -> ENROLLED -> cancel -> REFUNDED promotes p2
        assertEquals(PaymentResult.PAID, enrollment.pay("p1", true, 19L));
        assertEquals(CancelResult.REFUNDED, enrollment.cancel("p1"));
        assertEquals(Status.PENDING_PAYMENT, enrollment.getStatus("p2"));
        assertTrue(enrollment.getWaitlistSnapshot().isEmpty());

        // Now p2 pays and cancels when waitlist is empty
        assertEquals(PaymentResult.PAID, enrollment.pay("p2", true, 20L));
        assertEquals(CancelResult.REFUNDED, enrollment.cancel("p2"));
        assertEquals(Status.CANCELLED, enrollment.getStatus("p2"));
    }
}

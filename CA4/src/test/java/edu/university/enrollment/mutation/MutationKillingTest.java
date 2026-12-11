package edu.university.enrollment.mutation;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.CancelResult;
import edu.university.enrollment.CourseEnrollment.PaymentResult;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mutation-killing tests eliminating Revealability, Propagation, and OO-override blind spots
 * identified via RIPR analysis.
 */
class MutationKillingTest {

    @Test
    void killRegistrationAuditLogSideEffects() {
        CourseEnrollment ce = new CourseEnrollment(1, 1000L, true);

        // REJECTED audit
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new Participant("bad", 15, 0, false, true), 5L));

        // PAYMENT_REQUIRED audit with exact amount and timestamp
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                ce.register(new Participant("p1", 25, 1, false, true), 12L));

        // WAITLISTED audit
        assertEquals(RegistrationResult.WAITLISTED,
                ce.register(new Participant("p2", 25, 0, false, true), 13L));

        assertEquals(List.of(
                "REJECTED:bad:AGE_OUT_OF_RANGE",
                "PAYMENT_REQUIRED:p1:750:12",
                "WAITLISTED:p2"
        ), ce.getAuditLog());
    }

    @Test
    void killPayAuditLogSideEffectsAndNonLockedGuard() {
        CourseEnrollment ce = new CourseEnrollment(2, 500L, false);
        ce.register(new Participant("p1", 25, 0, false, true), 10L);
        ce.register(new Participant("p2", 25, 0, false, true), 10L);

        // Normal PENDING_PAYMENT success must log PAYMENT_ACCEPTED and must NOT log UNLOCKED (kills L109 & L117)
        assertEquals(PaymentResult.PAID, ce.pay("p1", true, 11L));
        assertFalse(ce.getAuditLog().contains("UNLOCKED:p1"));
        assertTrue(ce.getAuditLog().contains("PAYMENT_ACCEPTED:p1"));

        // Negative epoch minute on PENDING_PAYMENT would also expose L109 if guarded wrongly
        CourseEnrollment negTime = new CourseEnrollment(1, 500L, false);
        negTime.register(new Participant("neg", 25, 0, false, true), -50L);
        assertEquals(PaymentResult.PAID, negTime.pay("neg", true, -10L));
        assertFalse(negTime.getAuditLog().contains("UNLOCKED:neg"));

        // Failed attempts 1, 2, 3 -> LOCKED -> UNLOCKED -> PAYMENT_ACCEPTED (kills L112, L121, L125)
        assertEquals(PaymentResult.FAILED, ce.pay("p2", false, 20L));
        assertEquals(PaymentResult.FAILED, ce.pay("p2", false, 21L));
        assertEquals(PaymentResult.LOCKED, ce.pay("p2", false, 22L)); // lockedUntil = 37
        assertEquals(PaymentResult.PAID, ce.pay("p2", true, 37L));

        assertEquals(List.of(
                "PAYMENT_REQUIRED:p1:475:10",
                "PAYMENT_REQUIRED:p2:475:10",
                "PAYMENT_ACCEPTED:p1",
                "PAYMENT_FAILED:p2:1",
                "PAYMENT_FAILED:p2:2",
                "PAYMENT_FAILED:p2:3",
                "LOCKED:p2:37",
                "UNLOCKED:p2",
                "PAYMENT_ACCEPTED:p2"
        ), ce.getAuditLog());
    }

    @Test
    void killCancelAndPromotionAuditLogSideEffects() {
        CourseEnrollment ce = new CourseEnrollment(1, 200L, false);
        ce.register(new Participant("p1", 25, 0, false, true), 1L);
        ce.register(new Participant("p2", 25, 0, false, true), 2L);
        ce.register(new Participant("p3", 25, 0, false, true), 3L);

        // Cancel waitlisted p2 -> logs CANCELLED:p2 (not REFUNDED:p2)
        assertEquals(CancelResult.CANCELLED, ce.cancel("p2"));

        // Pay p1, then cancel ENROLLED p1 -> logs REFUNDED:p1 and PROMOTED:p3 (kills L138 & L149)
        assertEquals(PaymentResult.PAID, ce.pay("p1", true, 4L));
        assertEquals(CancelResult.REFUNDED, ce.cancel("p1"));

        // Cancel promoted PENDING_PAYMENT p3 -> logs CANCELLED:p3 (kills L138 refund ternary branches)
        assertEquals(CancelResult.CANCELLED, ce.cancel("p3"));

        assertEquals(List.of(
                "PAYMENT_REQUIRED:p1:190:1",
                "WAITLISTED:p2",
                "WAITLISTED:p3",
                "CANCELLED:p2",
                "PAYMENT_ACCEPTED:p1",
                "REFUNDED:p1",
                "PROMOTED:p3",
                "CANCELLED:p3"
        ), ce.getAuditLog());
    }

    @Test
    void killScholarshipOoMaximumDiscountAndPrerequisiteOverride() {
        // Kills ScholarshipParticipant.hasPrerequisiteWaiver() (L17)
        ScholarshipParticipant noWaiverNoTest =
                new ScholarshipParticipant("s1", 25, 1, false, false, 40, false);
        ScholarshipParticipant withWaiverNoTest =
                new ScholarshipParticipant("s2", 25, 1, false, false, 10, true);

        assertFalse(noWaiverNoTest.hasPrerequisiteWaiver());
        assertTrue(withWaiverNoTest.hasPrerequisiteWaiver());

        // Kills ScholarshipParticipant.satisfiesCoursePrerequisite() (L26)
        assertFalse(noWaiverNoTest.satisfiesCoursePrerequisite(true));
        assertTrue(noWaiverNoTest.satisfiesCoursePrerequisite(false));
        assertTrue(withWaiverNoTest.satisfiesCoursePrerequisite(true));

        // Kills ScholarshipParticipant.getMaximumDiscountPercent() (L21) directly & via loyalty propagation
        assertEquals(40, noWaiverNoTest.getMaximumDiscountPercent());
        assertEquals(15, withWaiverNoTest.getMaximumDiscountPercent());

        // With completed=1, passedTest=true, sch=40:
        // L93 gets 40 (NOT 0 or 15), L98 adds +10 loyalty -> 50, L100 max(50, 40) = 50 -> payable 500
        ScholarshipParticipant loyaltyAndScholarship =
                new ScholarshipParticipant("s3", 35, 1, false, true, 40, false);
        CourseEnrollment ce = new CourseEnrollment(2, 1000L, true);
        assertEquals(500L, ce.calculatePayableAmount(loyaltyAndScholarship));
    }
}

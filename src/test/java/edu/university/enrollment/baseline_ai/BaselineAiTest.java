package edu.university.enrollment.baseline_ai;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BaselineAiTest {

    private CourseEnrollment enrollment;

    @BeforeEach
    void setUp() {
        // capacity 1, base price 100, regular course
        enrollment = new CourseEnrollment(1, 100L, false);
    }

    @Test
    void testSuccessfulRegistrationAndPayment() {
        Participant p = new Participant("P1", 25, 1, false, true);
        assertEquals(CourseEnrollment.RegistrationResult.PAYMENT_REQUIRED, enrollment.register(p, 0L));
        assertEquals(CourseEnrollment.Status.PENDING_PAYMENT, enrollment.getStatus("P1"));

        // Payable amount: base 100, discount 15 (completedCourses > 0) + 10 (loyalty: completedCourses>0, passedTest, age<=30) = 25% -> 75
        assertEquals(75L, enrollment.getPayableAmount("P1"));

        CourseEnrollment.PaymentResult result = enrollment.pay("P1", true, 10L);
        assertEquals(CourseEnrollment.PaymentResult.PAID, result);
        assertEquals(CourseEnrollment.Status.ENROLLED, enrollment.getStatus("P1"));
    }

    @Test
    void testValidationRejections() {
        // Age out of range (< 16)
        Participant underage = new Participant("P2", 15, 0, false, true);
        assertEquals(CourseEnrollment.RegistrationResult.REJECTED, enrollment.register(underage, 0L));
        assertEquals(CourseEnrollment.Status.REJECTED, enrollment.getStatus("P2"));

        // Blacklisted
        Participant blacklisted = new Participant("P3", 20, 0, true, true);
        assertEquals(CourseEnrollment.RegistrationResult.REJECTED, enrollment.register(blacklisted, 0L));
        assertEquals(CourseEnrollment.Status.REJECTED, enrollment.getStatus("P3"));
    }

    @Test
    void testWaitlistingAndPromotion() {
        CourseEnrollment smallCourse = new CourseEnrollment(1, 200L, false);
        Participant p1 = new Participant("P1", 25, 0, false, true);
        Participant p2 = new Participant("P2", 25, 0, false, true);

        assertEquals(CourseEnrollment.RegistrationResult.PAYMENT_REQUIRED, smallCourse.register(p1, 0L));
        assertEquals(CourseEnrollment.RegistrationResult.WAITLISTED, smallCourse.register(p2, 0L));
        assertEquals(CourseEnrollment.Status.WAITLISTED, smallCourse.getStatus("P2"));
        assertTrue(smallCourse.getWaitlistSnapshot().contains("P2"));

        // Minimal Phase-0 fix: P1 must complete payment (ENROLLED) before cancel() refunds & promotes P2
        assertEquals(CourseEnrollment.PaymentResult.PAID, smallCourse.pay("P1", true, 1L));
        // Cancel P1, should promote P2 to P2 being PENDING_PAYMENT
        assertEquals(CourseEnrollment.CancelResult.REFUNDED, smallCourse.cancel("P1"));
        assertEquals(CourseEnrollment.Status.CANCELLED, smallCourse.getStatus("P1"));
        assertEquals(CourseEnrollment.Status.PENDING_PAYMENT, smallCourse.getStatus("P2"));
        assertFalse(smallCourse.getWaitlistSnapshot().contains("P2"));
    }

    @Test
    void testPaymentFailureAndLocking() {
        Participant p = new Participant("P1", 25, 0, false, true);
        enrollment.register(p, 0L);

        // Fail 1 & 2
        assertEquals(CourseEnrollment.PaymentResult.FAILED, enrollment.pay("P1", false, 1L));
        assertEquals(1, enrollment.getFailedAttempts("P1"));
        assertEquals(CourseEnrollment.PaymentResult.FAILED, enrollment.pay("P1", false, 2L));
        assertEquals(2, enrollment.getFailedAttempts("P1"));

        // Fail 3 -> Locks for 15 minutes (until minute 15 + 3 = 18)
        assertEquals(CourseEnrollment.PaymentResult.LOCKED, enrollment.pay("P1", false, 3L));
        assertEquals(CourseEnrollment.Status.LOCKED, enrollment.getStatus("P1"));

        // Trying to pay while locked before unlock time
        assertEquals(CourseEnrollment.PaymentResult.LOCKED, enrollment.pay("P1", true, 10L));

        // Trying to pay after unlock time (nowEpochMinute = 20 >= 18)
        assertEquals(CourseEnrollment.PaymentResult.PAID, enrollment.pay("P1", true, 20L));
        assertEquals(CourseEnrollment.Status.ENROLLED, enrollment.getStatus("P1"));
    }

    @Test
    void testScholarshipParticipantDiscountsAndWaivers() {
        CourseEnrollment advancedEnrollment = new CourseEnrollment(5, 1000L, true);
        // Scholarship participant with 50% scholarship and prerequisite waiver, but has NOT passed placement test
        ScholarshipParticipant sp = new ScholarshipParticipant("SP1", 40, 0, false, false, 50, true);

        assertEquals(CourseEnrollment.RegistrationResult.PAYMENT_REQUIRED, advancedEnrollment.register(sp, 0L));
        assertEquals(CourseEnrollment.Status.PENDING_PAYMENT, advancedEnrollment.getStatus("SP1"));
        // Discount max(5 (completed=0 -> 5%), 50%) = 50%. Payable = 1000 - 500 = 500
        assertEquals(500L, advancedEnrollment.getPayableAmount("SP1"));
    }
}

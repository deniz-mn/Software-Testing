package edu.university.enrollment.blackbox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.PaymentResult;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.CourseEnrollment.Status;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Specification-based (black-box) tests covering final EP partitions,
 * B-1 / B / B+1 boundaries, and dependent boundaries.
 */
class EpBvaBlackboxTest {

    @ParameterizedTest(name = "Invalid constructor capacity={0}, basePrice={1}")
    @CsvSource({
            "0, 0",
            "-1, 100",
            "1, -1",
            "2, -100"
    })
    void constructorInvalidPartitionsThrowIllegalArgument(int capacity, long basePrice) {
        assertThrows(IllegalArgumentException.class,
                () -> new CourseEnrollment(capacity, basePrice, false));
    }

    @ParameterizedTest(name = "Valid constructor capacity={0}, basePrice={1}, adv={2}")
    @CsvSource({
            "1, 0, false",
            "1, 1, true",
            "2, 1000, false"
    })
    void constructorBoundaryValidPartitions(int capacity, long basePrice, boolean advanced) {
        CourseEnrollment enrollment = new CourseEnrollment(capacity, basePrice, advanced);
        assertEquals(capacity, enrollment.getCapacity());
        assertEquals(0L, enrollment.calculatePayableAmount(
                new Participant("p", 20, 0, false, false)) * (basePrice == 0 ? 1 : 0));
    }

    @Test
    void participantIdPartitionsNullBlankTrimmedAndDuplicate() {
        assertThrows(NullPointerException.class,
                () -> new Participant(null, 20, 0, false, true));

        CourseEnrollment enrollment = new CourseEnrollment(3, 1000L, false);
        assertThrows(NullPointerException.class, () -> enrollment.register(null, 0L));

        assertEquals(RegistrationResult.REJECTED,
                enrollment.register(new Participant("", 20, 0, false, true), 1L));
        assertEquals(Status.REJECTED, enrollment.getStatus(""));

        CourseEnrollment enrollment2 = new CourseEnrollment(3, 1000L, false);
        assertEquals(RegistrationResult.REJECTED,
                enrollment2.register(new Participant("   \t ", 20, 0, false, true), 1L));
        assertEquals(Status.REJECTED, enrollment2.getStatus(""));

        // Trimmed ID and duplicate across whitespace variants
        Participant trimmed = new Participant("  u-10  ", 22, 0, false, true);
        assertEquals("u-10", trimmed.getId());
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, enrollment2.register(trimmed, 2L));
        assertEquals(RegistrationResult.ALREADY_PROCESSED,
                enrollment2.register(new Participant("u-10", 25, 1, false, true), 3L));
    }

    @ParameterizedTest(name = "Age validation boundary age={0} -> expected={1}")
    @CsvSource({
            "15, REJECTED",
            "16, PAYMENT_REQUIRED",
            "17, PAYMENT_REQUIRED",
            "99, PAYMENT_REQUIRED",
            "100, PAYMENT_REQUIRED",
            "101, REJECTED"
    })
    void ageValidationBoundaries(int age, RegistrationResult expected) {
        CourseEnrollment enrollment = new CourseEnrollment(2, 100L, false);
        Participant p = new Participant("p-" + age, age, 0, false, true);
        assertEquals(expected, enrollment.register(p, 0L));
    }

    @ParameterizedTest(name = "Completed courses boundary completed={0} -> result={1}, payable={2}")
    @CsvSource({
            "-1, REJECTED, 0",
            "0, PAYMENT_REQUIRED, 950",
            "1, PAYMENT_REQUIRED, 750",
            "2, PAYMENT_REQUIRED, 750"
    })
    void completedCoursesPartitionsAndBoundaries(int completed, RegistrationResult expectedResult, long expectedPayable) {
        CourseEnrollment enrollment = new CourseEnrollment(2, 1000L, false);
        Participant p = new Participant("c-" + completed, 25, completed, false, true);
        assertEquals(expectedResult, enrollment.register(p, 0L));
        assertEquals(expectedPayable, enrollment.getPayableAmount("c-" + completed));
    }

    @Test
    void blacklistedPartitionRejectsEvenWhenOtherwiseValid() {
        CourseEnrollment enrollment = new CourseEnrollment(2, 1000L, false);
        Participant blacklisted = new Participant("blk", 25, 3, true, true);
        assertEquals(RegistrationResult.REJECTED, enrollment.register(blacklisted, 0L));
        assertEquals(Status.REJECTED, enrollment.getStatus("blk"));
        assertTrue(blacklisted.isBlacklisted());
    }

    @ParameterizedTest(name = "Prerequisite dependent partition: adv={0}, sch={1}, test={2}, waiver={3} -> {4}")
    @CsvSource({
            "false, false, false, false, PAYMENT_REQUIRED",
            "false, false, true,  false, PAYMENT_REQUIRED",
            "true,  false, false, false, REJECTED",
            "true,  false, true,  false, PAYMENT_REQUIRED",
            "true,  true,  false, false, REJECTED",
            "true,  true,  false, true,  PAYMENT_REQUIRED",
            "true,  true,  true,  false, PAYMENT_REQUIRED",
            "true,  true,  true,  true,  PAYMENT_REQUIRED"
    })
    void prerequisiteDependentPartitions(boolean advanced, boolean isScholarship,
                                         boolean passedTest, boolean waiver,
                                         RegistrationResult expected) {
        CourseEnrollment enrollment = new CourseEnrollment(5, 1000L, advanced);
        Participant p = isScholarship
                ? new ScholarshipParticipant("s1", 25, 0, false, passedTest, 20, waiver)
                : new Participant("p1", 25, 0, false, passedTest);
        assertEquals(expected, enrollment.register(p, 0L));
    }

    @ParameterizedTest(name = "Scholarship validation boundary percent={0} -> {1}")
    @CsvSource({
            "-1, REJECTED",
            "0, PAYMENT_REQUIRED",
            "1, PAYMENT_REQUIRED",
            "99, PAYMENT_REQUIRED",
            "100, PAYMENT_REQUIRED",
            "101, REJECTED"
    })
    void scholarshipPercentValidationBoundaries(int percent, RegistrationResult expected) {
        CourseEnrollment enrollment = new CourseEnrollment(2, 1000L, false);
        ScholarshipParticipant sp = new ScholarshipParticipant("sp", 25, 0, false, true, percent, false);
        assertEquals(expected, enrollment.register(sp, 0L));
    }

    @ParameterizedTest(name = "Dependent age loyalty boundary: sch={0}, age={1} -> payable={2}")
    @CsvSource({
            "false, 29, 750",
            "false, 30, 750",
            "false, 31, 850",
            "true,  29, 750",
            "true,  30, 750",
            "true,  31, 750"
    })
    void dependentAgeLoyaltyBoundaryRegularVsScholarship(boolean isScholarship, int age, long expectedPayable) {
        CourseEnrollment enrollment = new CourseEnrollment(2, 1000L, false);
        Participant p = isScholarship
                ? new ScholarshipParticipant("s", age, 1, false, true, 10, false)
                : new Participant("p", age, 1, false, true);
        assertEquals(expectedPayable, enrollment.calculatePayableAmount(p));
    }

    @ParameterizedTest(name = "Dependent scholarship dominance & 100% cap: completed={0}, passed={1}, sch={2} -> payable={3}")
    @CsvSource({
            // completed=0 => super max discount = 5%; boundary around 5
            "0, false, 4,  950",
            "0, false, 5,  950",
            "0, false, 6,  940",
            // completed=1 => super max discount = 15%; boundary around 15
            "1, false, 14, 850",
            "1, false, 15, 850",
            "1, false, 16, 840",
            // loyalty (+10%) active => 100% cap shifts to scholarship=90 (89, 90, 91)
            "1, true,  89, 10",
            "1, true,  90, 0",
            "1, true,  91, 0"
    })
    void dependentScholarshipDominanceAndCapBoundaries(int completed, boolean passedTest,
                                                         int scholarshipPercent, long expectedPayable) {
        CourseEnrollment enrollment = new CourseEnrollment(2, 1000L, false);
        ScholarshipParticipant sp = new ScholarshipParticipant(
                "sp", 25, completed, false, passedTest, scholarshipPercent, false);
        assertEquals(expectedPayable, enrollment.calculatePayableAmount(sp));
    }

    @Test
    void capacityBoundaryExcludesRejectedAndWaitlistedIncludesPendingEnrolledLocked() {
        CourseEnrollment enrollment = new CourseEnrollment(2, 100L, false);

        // REJECTED does not consume capacity
        assertEquals(RegistrationResult.REJECTED,
                enrollment.register(new Participant("rej", 10, 0, false, true), 1L));

        // Slot 1: PENDING_PAYMENT -> LOCKED
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                enrollment.register(new Participant("u1", 22, 0, false, true), 2L));
        enrollment.pay("u1", false, 3L);
        enrollment.pay("u1", false, 4L);
        assertEquals(PaymentResult.LOCKED, enrollment.pay("u1", false, 5L));

        // Slot 2 (boundary capacity - 1 = 1 -> becomes 2): PENDING_PAYMENT -> ENROLLED
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                enrollment.register(new Participant("u2", 22, 0, false, true), 6L));
        assertEquals(PaymentResult.PAID, enrollment.pay("u2", true, 7L));

        // Active count == capacity (2): next valid participant must be WAITLISTED
        assertEquals(RegistrationResult.WAITLISTED,
                enrollment.register(new Participant("u3", 22, 0, false, true), 8L));
        assertEquals(Status.WAITLISTED, enrollment.getStatus("u3"));

        // Cancelling u2 frees 1 slot and promotes u3; active count is 2 again (LOCKED + PENDING_PAYMENT)
        enrollment.cancel("u2");
        assertEquals(Status.PENDING_PAYMENT, enrollment.getStatus("u3"));
        assertEquals(RegistrationResult.WAITLISTED,
                enrollment.register(new Participant("u4", 22, 0, false, true), 9L));
    }

    @ParameterizedTest(name = "Lock expiry boundary at lockedUntil=20: payAt={0} -> {1}")
    @CsvSource({
            "19, LOCKED",
            "20, PAID",
            "21, PAID"
    })
    void lockExpiryTimeBoundaries(long payTime, PaymentResult expected) {
        CourseEnrollment enrollment = new CourseEnrollment(2, 100L, false);
        enrollment.register(new Participant("u1", 22, 0, false, true), 0L);

        assertEquals(PaymentResult.FAILED, enrollment.pay("u1", false, 3L));
        assertEquals(PaymentResult.FAILED, enrollment.pay("u1", false, 4L));
        assertEquals(PaymentResult.LOCKED, enrollment.pay("u1", false, 5L)); // lockedUntil = 5 + 15 = 20
        assertEquals(20L, enrollment.getLockedUntil("u1"));

        assertEquals(expected, enrollment.pay("u1", true, payTime));
    }

    @ValueSource(longs = {0L, 1L, 99L})
    @ParameterizedTest(name = "Payable truncation check for basePrice={0}")
    void calculatePayableAmountIntegerDivisionAndZeroPrice(long basePrice) {
        CourseEnrollment enrollment = new CourseEnrollment(1, basePrice, false);
        Participant p = new Participant("p", 25, 0, false, false); // 5% discount
        long expected = basePrice - (basePrice * 5 / 100);
        assertEquals(expected, enrollment.calculatePayableAmount(p));
        assertFalse(p.hasPassedPlacementTest());
    }
}

package edu.university.enrollment.whitebox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.CourseEnrollment.Status;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Structural (white-box) tests covering:
 * - 100% Edge-Pair Coverage on validateParticipant (// TARGET: CFG) via 10 minimal Test Paths.
 * - 100% CACC (Correlated Active Clause Coverage) on eligibleForLoyaltyDiscount (// TARGET: CACC).
 */
class WhiteboxCoverageTest {

    // =========================================================================
    // Part 2-1: CFG & Edge-Pair Minimal Test Paths on validateParticipant()
    // CFG Nodes:
    //   0:Entry -> 1(L79a:id.isBlank) -> 2(L79b:ret EMPTY_ID) -> 17:Exit
    //   3(L80a:age<16) -> 5(L80c:ret AGE) -> 17
    //   4(L80b:age>100) -> 5(L80c:ret AGE) -> 17
    //   6(L81a:blacklisted) -> 7(L81b:ret BLACKLISTED) -> 17
    //   8(L82a:completed<0) -> 9(L82b:ret INVALID_HISTORY) -> 17
    //   10(L83a:!prereq) -> 11(L83b:ret PREREQUISITE) -> 17
    //   12(L84:instanceof Scholarship) -> 13(L85a:sch<0) -> 15(L86:ret INVALID_SCH) -> 17
    //   14(L85b:sch>100) -> 15(L86:ret INVALID_SCH) -> 17
    //   16(L88:ret null) -> 17:Exit
    // =========================================================================

    @Test
    void cfgPath1_emptyId_covers_0_1_2_17() {
        // Test Path P1: [0, 1, 2, 17] -> TRs: (0,1,2), (1,2,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new Participant("   ", 25, 0, false, true), 1L));
        assertTrue(ce.getAuditLog().contains("REJECTED::EMPTY_ID"));
    }

    @Test
    void cfgPath2_ageBelowMin_covers_0_1_3_5_17() {
        // Test Path P2: [0, 1, 3, 5, 17] -> TRs: (0,1,3), (1,3,5), (3,5,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new Participant("p2", 15, 0, false, true), 1L));
        assertTrue(ce.getAuditLog().contains("REJECTED:p2:AGE_OUT_OF_RANGE"));
    }

    @Test
    void cfgPath3_ageAboveMax_covers_0_1_3_4_5_17() {
        // Test Path P3: [0, 1, 3, 4, 5, 17] -> TRs: (1,3,4), (3,4,5), (4,5,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new Participant("p3", 101, 0, false, true), 1L));
        assertTrue(ce.getAuditLog().contains("REJECTED:p3:AGE_OUT_OF_RANGE"));
    }

    @Test
    void cfgPath4_blacklisted_covers_0_1_3_4_6_7_17() {
        // Test Path P4: [0, 1, 3, 4, 6, 7, 17] -> TRs: (3,4,6), (4,6,7), (6,7,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new Participant("p4", 25, 0, true, true), 1L));
        assertTrue(ce.getAuditLog().contains("REJECTED:p4:BLACKLISTED"));
    }

    @Test
    void cfgPath5_negativeCompletedCourses_covers_0_1_3_4_6_8_9_17() {
        // Test Path P5: [0, 1, 3, 4, 6, 8, 9, 17] -> TRs: (4,6,8), (6,8,9), (8,9,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new Participant("p5", 25, -1, false, true), 1L));
        assertTrue(ce.getAuditLog().contains("REJECTED:p5:INVALID_HISTORY"));
    }

    @Test
    void cfgPath6_prerequisiteFailed_covers_0_1_3_4_6_8_10_11_17() {
        // Test Path P6: [0, 1, 3, 4, 6, 8, 10, 11, 17] -> TRs: (6,8,10), (8,10,11), (10,11,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new Participant("p6", 25, 0, false, false), 1L));
        assertTrue(ce.getAuditLog().contains("REJECTED:p6:PREREQUISITE"));
    }

    @Test
    void cfgPath7_validRegularParticipant_covers_0_1_3_4_6_8_10_12_16_17() {
        // Test Path P7: [0, 1, 3, 4, 6, 8, 10, 12, 16, 17] -> TRs: (8,10,12), (10,12,16), (12,16,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                ce.register(new Participant("p7", 25, 0, false, true), 1L));
        assertEquals(Status.PENDING_PAYMENT, ce.getStatus("p7"));
    }

    @Test
    void cfgPath8_scholarshipBelowZero_covers_0_1_3_4_6_8_10_12_13_15_17() {
        // Test Path P8: [0, 1, 3, 4, 6, 8, 10, 12, 13, 15, 17] -> TRs: (10,12,13), (12,13,15), (13,15,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new ScholarshipParticipant("p8", 25, 0, false, true, -1, false), 1L));
        assertTrue(ce.getAuditLog().contains("REJECTED:p8:INVALID_SCHOLARSHIP"));
    }

    @Test
    void cfgPath9_scholarshipAboveHundred_covers_0_1_3_4_6_8_10_12_13_14_15_17() {
        // Test Path P9: [0, 1, 3, 4, 6, 8, 10, 12, 13, 14, 15, 17] -> TRs: (12,13,14), (13,14,15), (14,15,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.REJECTED,
                ce.register(new ScholarshipParticipant("p9", 25, 0, false, true, 101, false), 1L));
        assertTrue(ce.getAuditLog().contains("REJECTED:p9:INVALID_SCHOLARSHIP"));
    }

    @Test
    void cfgPath10_validScholarshipParticipant_covers_0_1_3_4_6_8_10_12_13_14_16_17() {
        // Test Path P10: [0, 1, 3, 4, 6, 8, 10, 12, 13, 14, 16, 17] -> TRs: (13,14,16), (14,16,17)
        CourseEnrollment ce = new CourseEnrollment(2, 100L, true);
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                ce.register(new ScholarshipParticipant("p10", 25, 0, false, true, 0, false), 1L));
        assertEquals(Status.PENDING_PAYMENT, ce.getStatus("p10"));
    }

    // =========================================================================
    // Part 2-2: CACC on calculatePayableAmount() predicate:
    //   P = a && b && (c || d)
    //   a: completedCourses > 0
    //   b: hasPassedPlacementTest()
    //   c: age <= 30
    //   d: instanceof ScholarshipParticipant
    // Base price = 1000L so every +10% loyalty change drops payable by 100L.
    // =========================================================================

    @Test
    void cacc_majorClauseA_completedCoursesGreaterThanZero() {
        CourseEnrollment ce = new CourseEnrollment(2, 1000L, false);
        // a=T, b=T, c=T, d=F => P=T (15% + 10% loyalty = 25% -> 750)
        Participant aTrue = new Participant("aT", 25, 1, false, true);
        // a=F, b=T, c=T, d=F => P=F (5% + 0% = 5% -> 950)
        Participant aFalse = new Participant("aF", 25, 0, false, true);

        assertEquals(750L, ce.calculatePayableAmount(aTrue));
        assertEquals(950L, ce.calculatePayableAmount(aFalse));
    }

    @Test
    void cacc_majorClauseB_passedPlacementTest() {
        CourseEnrollment ce = new CourseEnrollment(2, 1000L, false);
        // a=T, b=T, c=T, d=F => P=T (15% + 10% = 25% -> 750)
        Participant bTrue = new Participant("bT", 25, 1, false, true);
        // a=T, b=F, c=T, d=F => P=F (15% + 0% = 15% -> 850)
        Participant bFalse = new Participant("bF", 25, 1, false, false);

        assertEquals(750L, ce.calculatePayableAmount(bTrue));
        assertEquals(850L, ce.calculatePayableAmount(bFalse));
    }

    @Test
    void cacc_majorClauseC_ageAtMost30WithNonScholarship() {
        CourseEnrollment ce = new CourseEnrollment(2, 1000L, false);
        // Minor clauses fixed: a=T, b=T, d=F
        // c=T (age=30) => P=T (15% + 10% = 25% -> 750)
        Participant cTrue = new Participant("cT", 30, 1, false, true);
        // c=F (age=31) => P=F (15% + 0% = 15% -> 850)
        Participant cFalse = new Participant("cF", 31, 1, false, true);

        assertEquals(750L, ce.calculatePayableAmount(cTrue));
        assertEquals(850L, ce.calculatePayableAmount(cFalse));
    }

    @Test
    void cacc_majorClauseD_scholarshipOverridesAgeOver30() {
        CourseEnrollment ce = new CourseEnrollment(2, 1000L, false);
        // Minor clauses fixed: a=T, b=T, c=F (age=31)
        // d=T (ScholarshipParticipant with scholarship=0 so extra 10% is strictly loyalty) => P=T (15% + 10% = 25% -> 750)
        Participant dTrue = new ScholarshipParticipant("dT", 31, 1, false, true, 0, false);
        // d=F (regular Participant, age=31) => P=F (15% + 0% = 15% -> 850)
        Participant dFalse = new Participant("dF", 31, 1, false, true);

        assertEquals(750L, ce.calculatePayableAmount(dTrue));
        assertEquals(850L, ce.calculatePayableAmount(dFalse));
    }
}

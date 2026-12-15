package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.examscheduler.constraint.TestModels.course;
import static com.examscheduler.constraint.TestModels.room;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the pre-scheduling feasibility check. Slots are 60 minutes unless stated otherwise. */
public class FeasibilityCheckerTest {

    private final List<Classroom> twoRooms = List.of(room("C-101", 40), room("C-102", 35));

    @Test
    void reasonableInputIsFeasible() {
        FeasibilityChecker checker = new FeasibilityChecker(3, 4, 60);
        FeasibilityReport report = checker.check(List.of(
                course("MATH", 60, "s1", "s2"),
                course("PHYS", 90, "s1", "s3"),
                course("CHEM", 120, "s2", "s3")), twoRooms);
        assertTrue(report.isFeasible(), report.getSummary());
        assertEquals(0, report.getSuggestedMinimumDays());
    }

    @Test
    void emptyInputIsFeasible() {
        assertTrue(new FeasibilityChecker(1, 1, 60).check(List.of(), twoRooms).isFeasible());
        assertTrue(new FeasibilityChecker(1, 1, 60).check(null, null).isFeasible());
    }

    // ---------- rule 1: exam length ----------

    @Test
    void examLongerThanADayIsReported() {
        FeasibilityChecker checker = new FeasibilityChecker(5, 2, 60);     // a day is 120 minutes
        FeasibilityReport report = checker.check(List.of(course("LONG", 150, "s1")), twoRooms);
        assertFalse(report.isFeasible());
        assertEquals(ConstraintType.EXAM_DURATION_SLOT, report.getProblems().get(0).getType());
        assertEquals(3, report.getSuggestedMinimumSlotsPerDay());
    }

    @Test
    void examFillingTheWholeDayIsFine() {
        FeasibilityChecker checker = new FeasibilityChecker(1, 2, 60);
        assertTrue(checker.check(List.of(course("FULL", 120, "s1")), twoRooms).isFeasible());
    }

    @Test
    void invalidDurationIsReported() {
        FeasibilityReport report = new FeasibilityChecker(2, 4, 60)
                .check(List.of(course("BAD", 0, "s1")), twoRooms);
        assertFalse(report.isFeasible());
        assertEquals("BAD", report.getProblems().get(0).getCourseCode());
    }

    // ---------- rule 2: room capacity ----------

    @Test
    void seventyStudentsFitInFortyPlusThirtyFive() {
        FeasibilityReport report = new FeasibilityChecker(1, 4, 60)
                .check(List.of(bigCourse("BIG", 70)), twoRooms);
        assertTrue(report.isFeasible(), report.getSummary());
    }

    @Test
    void courseLargerThanAllRoomsIsReported() {
        FeasibilityReport report = new FeasibilityChecker(10, 4, 60)
                .check(List.of(bigCourse("HUGE", 76)), twoRooms);
        assertFalse(report.isFeasible());
        assertTrue(report.needsMoreClassroomCapacity());
        assertEquals(ConstraintType.CLASSROOM_CAPACITY, report.getProblems().get(0).getType());
    }

    @Test
    void noClassroomsIsReported() {
        FeasibilityReport report = new FeasibilityChecker(2, 4, 60)
                .check(List.of(course("MATH", 60, "s1")), List.of());
        assertFalse(report.isFeasible());
        assertTrue(report.needsMoreClassroomCapacity());
    }

    // ---------- rule 3: student load ----------

    @Test
    void threeExamsOnOneDayIsImpossible() {
        FeasibilityReport report = new FeasibilityChecker(1, 6, 60).check(List.of(
                course("A", 60, "s1"), course("B", 60, "s1"), course("C", 60, "s1")), twoRooms);
        assertFalse(report.isFeasible());
        assertEquals(ConstraintType.MAX_EXAMS_PER_DAY, report.getProblems().get(0).getType());
        assertEquals("s1", report.getProblems().get(0).getStudentId());
        assertEquals(2, report.getSuggestedMinimumDays());
    }

    @Test
    void twoExamsPerDayAreAllowed() {
        FeasibilityReport report = new FeasibilityChecker(2, 4, 60).check(List.of(
                course("A", 60, "s1"), course("B", 60, "s1"),
                course("C", 60, "s1"), course("D", 60, "s1")), twoRooms);
        assertTrue(report.isFeasible(), report.getSummary());
    }

    @Test
    void onlyOneExamPerDayWhenTheGapDoesNotFit() {
        // 2 slots per day: slot 1 + free slot + slot 3 does not exist, so 1 exam per day
        FeasibilityReport report = new FeasibilityChecker(1, 2, 60).check(List.of(
                course("A", 60, "s1"), course("B", 60, "s1")), twoRooms);
        assertFalse(report.isFeasible());
        assertEquals(2, report.getSuggestedMinimumDays());
        assertTrue(report.getProblems().get(0).getMessage().contains("only 1 exam per day"));
    }

    @Test
    void longExamsCanAlsoBlockTheSecondDailyExam() {
        // 4 slots per day: two 2-slot exams need 2 + 1 + 2 = 5 slots
        FeasibilityChecker checker = new FeasibilityChecker(1, 4, 60);
        assertFalse(checker.check(List.of(course("A", 120, "s1"), course("B", 120, "s1")), twoRooms).isFeasible());
        assertTrue(checker.check(List.of(course("A", 120, "s1"), course("B", 60, "s1")), twoRooms).isFeasible());
    }

    // ---------- rule 4: total classroom time ----------

    @Test
    void tooManyExamsForTheRoomsIsReported() {
        // 1 room x 1 day x 2 slots = 2 room-slots, but 3 one-slot exams (different students)
        FeasibilityReport report = new FeasibilityChecker(1, 2, 60).check(List.of(
                course("A", 60, "a"), course("B", 60, "b"), course("C", 60, "c")),
                List.of(room("R1", 50)));
        assertFalse(report.isFeasible());
        assertEquals(ConstraintType.CLASSROOM_CONFLICT, report.getProblems().get(0).getType());
        assertEquals(2, report.getSuggestedMinimumDays());
    }

    @Test
    void splitExamsUseSeveralRoomSlots() {
        // BIG needs both rooms (70 students) for 1 slot = 2 room-slots; 2 rooms x 1 slot = 2 -> fits exactly
        FeasibilityChecker oneSlot = new FeasibilityChecker(1, 1, 60);
        assertTrue(oneSlot.check(List.of(bigCourse("BIG", 70)), twoRooms).isFeasible());
        // one more small exam no longer fits
        assertFalse(oneSlot.check(List.of(bigCourse("BIG", 70), course("X", 60, "x")), twoRooms).isFeasible());
    }

    @Test
    void minimumRoomsUsesLargestRoomsFirst() {
        List<Integer> caps = List.of(40, 35, 10);
        assertEquals(1, FeasibilityChecker.minimumRooms(0, caps));
        assertEquals(1, FeasibilityChecker.minimumRooms(40, caps));
        assertEquals(2, FeasibilityChecker.minimumRooms(41, caps));
        assertEquals(3, FeasibilityChecker.minimumRooms(85, caps));
        assertEquals(-1, FeasibilityChecker.minimumRooms(86, caps));
    }

    // ---------- settings and summary ----------

    @Test
    void nonPositiveSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FeasibilityChecker(0, 4, 60));
        assertThrows(IllegalArgumentException.class, () -> new FeasibilityChecker(2, 0, 60));
        assertThrows(IllegalArgumentException.class, () -> new FeasibilityChecker(2, 4, 0));
    }

    @Test
    void summaryListsProblemsAndSuggestions() {
        FeasibilityReport report = new FeasibilityChecker(1, 2, 60).check(List.of(
                course("LONG", 180, "s1"), bigCourse("HUGE", 100)), twoRooms);
        String summary = report.getSummary();
        assertTrue(summary.contains("LONG"), summary);
        assertTrue(summary.contains("HUGE"), summary);
        assertTrue(summary.contains("slots per day to at least 3"), summary);
        assertTrue(summary.contains("Add classrooms"), summary);
    }

    private static Course bigCourse(String code, int size) {
        String[] ids = new String[size];
        for (int i = 0; i < size; i++) {
            ids[i] = code + "-s" + i;
        }
        return course(code, 60, ids);
    }
}

package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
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
        // The real Course refuses non-positive durations, so simulate bad data reaching the checker.
        Course bad = new Course("BAD", 60) {
            @Override
            public int getExamDurationMinutes() {
                return 0;
            }
        };
        FeasibilityReport report = new FeasibilityChecker(2, 4, 60)
                .check(List.of(bad), twoRooms);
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

    // ---------- rule 5: clash groups ----------

    @Test
    void clashGroupWithoutACommonStudentIsStillDetected() {
        // A, B, C pairwise share a student, but no student takes all three,
        // so rules 1-4 see no problem. 4 slots fit only 2 of them per day (1 + gap + 1).
        List<Course> courses = List.of(
                course("A", 60, "s1", "s2"), course("B", 60, "s2", "s3"), course("C", 60, "s1", "s3"));
        FeasibilityReport oneDay = new FeasibilityChecker(1, 4, 60).check(courses, twoRooms);
        assertFalse(oneDay.isFeasible());
        assertEquals(ConstraintType.CONSECUTIVE_SLOT, oneDay.getProblems().get(0).getType());
        assertEquals(2, oneDay.getSuggestedMinimumDays());
        assertTrue(oneDay.getProblems().get(0).getMessage().contains("3 courses (A, B, C)"));

        assertTrue(new FeasibilityChecker(2, 4, 60).check(courses, twoRooms).isFeasible());
        // 5 slots: 1 + gap + 1 + gap + 1 fits all three in one day
        assertTrue(new FeasibilityChecker(1, 5, 60).check(courses, twoRooms).isFeasible());
    }

    @Test
    void coursesWithoutSharedStudentsDoNotFormAGroup() {
        List<Course> courses = List.of(course("A", 60, "s1"), course("B", 60, "s2"), course("C", 60, "s3"));
        assertTrue(new FeasibilityChecker(1, 1, 60).check(courses, List.of(room("R1", 10), room("R2", 10),
                room("R3", 10))).isFeasible());
    }

    @Test
    void longExamsInAClashGroupNeedOneDayEach() {
        // 2-slot exams in 4-slot days: 2 + gap + 2 = 5 > 4, so one per day
        List<Course> courses = List.of(
                course("A", 120, "s1", "s2"), course("B", 120, "s2", "s3"), course("C", 120, "s1", "s3"));
        FeasibilityReport report = new FeasibilityChecker(2, 4, 60).check(courses, twoRooms);
        assertFalse(report.isFeasible());
        assertEquals(3, report.getSuggestedMinimumDays());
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

    // ---------- message wording ----------

    @Test
    void manyTooLongExamsAreReportedInOneLine() {
        // 20 courses of 90 minutes, 1 slot of 60 minutes per day: the same problem for every course.
        List<Course> courses = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            courses.add(course(String.format("CourseCode_%02d", i), 90, "s" + i));
        }
        FeasibilityReport report = new FeasibilityChecker(10, 1, 60).check(courses, twoRooms);

        assertEquals(1, report.getProblems().size(), report.getSummary());
        String message = report.getProblems().get(0).getMessage();
        assertEquals("20 courses (CourseCode_01, CourseCode_02, CourseCode_03, CourseCode_04, CourseCode_05"
                + " and 15 more) need 2 slots (90 minutes), but a day has only 1 slot.", message);
        assertTrue(report.getSummary().contains("Increase the slots per day to at least 2"), report.getSummary());
    }

    @Test
    void differentExamLengthsGetSeparateLines() {
        FeasibilityReport report = new FeasibilityChecker(5, 1, 60).check(List.of(
                course("A", 90, "s1"), course("B", 90, "s2"), course("C", 150, "s3")), twoRooms);

        assertEquals(2, report.getProblems().size(), report.getSummary());
        assertEquals("2 courses (A, B) need 2 slots (90 minutes), but a day has only 1 slot.",
                report.getProblems().get(0).getMessage());
        assertEquals("Course C needs 3 slots (150 minutes), but a day has only 1 slot.",
                report.getProblems().get(1).getMessage());
        assertEquals("C", report.getProblems().get(1).getCourseCode());
        assertEquals(3, report.getSuggestedMinimumSlotsPerDay());
    }

    @Test
    void oneClashingExamPerDayUsesSingularWording() {
        // 90-minute exams in 30-minute slots take 3 slots; two of them plus a gap need 7 > 4 slots.
        FeasibilityReport report = new FeasibilityChecker(2, 4, 30).check(List.of(
                course("A", 90, "s1"), course("B", 90, "s1"), course("C", 90, "s1")), twoRooms);

        String summary = report.getSummary();
        assertTrue(summary.contains("only 1 of them fits in one day"), summary);
        assertFalse(summary.contains("of them fit in"), summary);
        assertTrue(summary.contains("at least 3 days are needed"), summary);
    }

    @Test
    void overloadedStudentsWithTheSameProblemAreGrouped() {
        // 3 students with the same 3 one-slot exams, 1 day: each has 3 exams but 1 day allows 2.
        FeasibilityReport report = new FeasibilityChecker(1, 6, 60).check(List.of(
                course("A", 60, "s1", "s2", "s3"),
                course("B", 60, "s1", "s2", "s3"),
                course("C", 60, "s1", "s2", "s3")), twoRooms);

        List<ConstraintViolation> load = report.getProblems().stream()
                .filter(p -> p.getType() == ConstraintType.MAX_EXAMS_PER_DAY).toList();
        assertEquals(1, load.size(), report.getSummary());
        assertEquals("3 students (s1, s2, s3) have 3 exams each, but 1 day allows at most 2"
                + " (at most 2 exams per day).", load.get(0).getMessage());
    }

    @Test
    void singularAndPluralUnitsAreCorrect() {
        assertEquals("1 slot", FeasibilityChecker.plural(1, "slot"));
        assertEquals("2 slots", FeasibilityChecker.plural(2, "slot"));
        assertEquals("1 more problem", FeasibilityChecker.plural(1, "more problem"));
        assertEquals("A, B", FeasibilityChecker.listed(List.of("A", "B")));
        assertEquals("1, 2, 3, 4, 5 and 2 more", FeasibilityChecker.listed(List.of("1", "2", "3", "4", "5", "6", "7")));
    }

    private static Course bigCourse(String code, int size) {
        String[] ids = new String[size];
        for (int i = 0; i < size; i++) {
            ids[i] = code + "-s" + i;
        }
        return course(code, 60, ids);
    }
}

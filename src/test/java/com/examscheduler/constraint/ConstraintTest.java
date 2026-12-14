package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.examscheduler.constraint.TestModels.course;
import static com.examscheduler.constraint.TestModels.exam;
import static com.examscheduler.constraint.TestModels.inRooms;
import static com.examscheduler.constraint.TestModels.list;
import static com.examscheduler.constraint.TestModels.room;
import static com.examscheduler.constraint.TestModels.student;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests for each hard constraint on its own. Slots are 60 minutes, 4 per day. */
public class ConstraintTest {

    private StudentOverlapConstraint overlap;
    private ConsecutiveSlotConstraint consecutive;
    private MaxExamsPerDayConstraint maxPerDay;
    private ExamDurationSlotConstraint duration;
    private ClassroomCapacityConstraint capacity;

    // s1 is in every course, s2 only in MATH, s3 only in PHYS
    private Course math;   // 60 min -> 1 slot
    private Course phys;   // 90 min -> 2 slots
    private Course chem;   // 60 min
    private Course art;    // 60 min, no shared students

    @BeforeEach
    void setUp() {
        overlap = new StudentOverlapConstraint();
        consecutive = new ConsecutiveSlotConstraint();
        maxPerDay = new MaxExamsPerDayConstraint();
        duration = new ExamDurationSlotConstraint(60, 4);
        capacity = new ClassroomCapacityConstraint();

        math = course("MATH101", 60, "s1", "s2");
        phys = course("PHYS101", 90, "s1", "s3");
        chem = course("CHEM101", 60, "s1");
        art = course("ART101", 60, "s9");
    }

    // ---------- Student overlap (SRS 2.2.1.4) ----------

    @Test
    void testStudentOverlapDetected() {
        Exam a = exam(math, 1, 1);
        Exam b = exam(chem, 1, 1); // same slot, shares s1
        assertFalse(overlap.isSatisfied(b, list(a)));
        assertEquals(1, overlap.validateAll(list(a, b)).size());
        assertEquals("s1", overlap.validateAll(list(a, b)).get(0).getStudentId());
    }

    @Test
    void overlapIsDetectedInLaterSlotOfMultiSlotExam() {
        Exam a = exam(phys, 1, 1); // slots 1-2
        Exam b = exam(chem, 1, 2); // slot 2 -> overlaps the second slot of PHYS
        assertTrue(overlap.hasOverlappingSlots(a, b));
        assertFalse(overlap.isSatisfied(b, list(a)));
    }

    @Test
    void sameSlotWithoutCommonStudentsIsNotAnOverlapViolation() {
        Exam a = exam(math, 1, 1);
        Exam b = exam(art, 1, 1);
        assertTrue(overlap.isSatisfied(b, list(a)));
        assertTrue(overlap.validateAll(list(a, b)).isEmpty());
    }

    @Test
    void sameSlotOnDifferentDaysDoesNotOverlap() {
        Exam a = exam(math, 1, 1);
        Exam b = exam(chem, 2, 1);
        assertFalse(overlap.hasOverlappingSlots(a, b));
        assertTrue(overlap.isSatisfied(b, list(a)));
    }

    // ---------- One free slot between same-day exams (SRS 2.2.1.5) ----------

    @Test
    void testConsecutiveSlotViolationDetected() {
        Exam a = exam(math, 1, 1);
        Exam b = exam(chem, 1, 2); // directly after, shares s1
        assertFalse(consecutive.hasRequiredBreak(a, b));
        assertFalse(consecutive.isSatisfied(b, list(a)));
        assertEquals(1, consecutive.validateAll(list(a, b)).size());
    }

    @Test
    void breakIsMeasuredFromLastSlotOfMultiSlotExam() {
        Exam a = exam(phys, 1, 1);          // slots 1-2
        assertFalse(consecutive.isSatisfied(exam(chem, 1, 3), list(a))); // starts right after slot 2
        assertTrue(consecutive.isSatisfied(exam(chem, 1, 4), list(a)));  // slot 3 is free
    }

    @Test
    void testNonConsecutiveSameDayExamsAllowed() {
        Exam a = exam(math, 1, 1);
        Exam b = exam(chem, 1, 3); // slot 2 is free
        assertTrue(consecutive.hasRequiredBreak(a, b));
        assertTrue(consecutive.isSatisfied(b, list(a)));
        assertTrue(consecutive.validateAll(list(a, b)).isEmpty());
    }

    @Test
    void lastSlotOfDayAndFirstSlotOfNextDayAreNotConsecutive() {
        Exam a = exam(math, 1, 4);
        Exam b = exam(chem, 2, 1);
        assertTrue(consecutive.isSatisfied(b, list(a)));
    }

    @Test
    void backToBackExamsWithoutCommonStudentsAreAllowed() {
        Exam a = exam(math, 1, 1);
        Exam b = exam(art, 1, 2);
        assertTrue(consecutive.isSatisfied(b, list(a)));
    }

    @Test
    void breakCheckIsSymmetric() {
        Exam early = exam(math, 1, 1);
        Exam late = exam(chem, 1, 2);
        assertFalse(consecutive.isSatisfied(early, list(late))); // candidate placed BEFORE existing exam
    }

    // ---------- Max two exams per day (SRS 2.2.1.6) ----------

    @Test
    void testMaxTwoExamsPerDayEnforced() {
        Course third = course("BIO101", 60, "s1");
        Exam a = exam(math, 1, 1);
        Exam b = exam(chem, 1, 3);
        Exam c = exam(third, 1, 5);
        assertTrue(maxPerDay.isSatisfied(b, list(a)));        // 2nd exam is fine
        assertFalse(maxPerDay.isSatisfied(c, list(a, b)));    // 3rd exam is not
        assertEquals(2, maxPerDay.countStudentExamsOnDay(student("s1"), 1, list(a, b)));
        assertEquals(1, maxPerDay.validateAll(list(a, b, c)).size());
    }

    @Test
    void thirdExamOnAnotherDayIsAllowed() {
        Course third = course("BIO101", 60, "s1");
        Exam a = exam(math, 1, 1);
        Exam b = exam(chem, 1, 3);
        assertTrue(maxPerDay.isSatisfied(exam(third, 2, 1), list(a, b)));
    }

    // ---------- Exam duration and slots (SRS 2.2.1.2 / 2.2.1.3) ----------

    @Test
    void testMultiSlotExamDurationCalculation() {
        assertEquals(1, duration.calculateRequiredSlots(60));
        assertEquals(2, duration.calculateRequiredSlots(90));   // SRS example
        assertEquals(2, duration.calculateRequiredSlots(120));
        assertEquals(3, duration.calculateRequiredSlots(121));
        assertEquals(1, duration.calculateRequiredSlots(1));
        assertThrows(IllegalArgumentException.class, () -> duration.calculateRequiredSlots(0));
    }

    @Test
    void examMustFitInsideOneDay() {
        assertTrue(duration.areSlotsConsecutiveAndWithinDay(3, 2));  // slots 3-4
        assertFalse(duration.areSlotsConsecutiveAndWithinDay(4, 2)); // would need slot 5
        assertFalse(duration.areSlotsConsecutiveAndWithinDay(0, 1));
        assertTrue(duration.isSatisfied(exam(phys, 1, 3), list()));
        assertFalse(duration.isSatisfied(exam(phys, 1, 4), list()));
    }

    @Test
    void unplacedExamIsReported() {
        Exam unplaced = exam(math, 0, 0);
        assertFalse(duration.isSatisfied(unplaced, list()));
        assertEquals(1, duration.validateAll(list(unplaced)).size());
    }

    @Test
    void invalidSlotSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ExamDurationSlotConstraint(0, 4));
        assertThrows(IllegalArgumentException.class, () -> new ExamDurationSlotConstraint(60, 0));
    }

    // ---------- Classrooms (SRS 2.2.1.7 - 2.2.1.9) ----------

    @Test
    void seventyStudentsFitInFortyPlusThirtyFive() {
        Course big = bigCourse("BIG", 70);
        Classroom r40 = room("C-101", 40);
        Classroom r35 = room("C-102", 35);
        assertTrue(capacity.hasSufficientCapacity(70, List.of(r40, r35)));
        assertFalse(capacity.hasSufficientCapacity(70, List.of(r40)));
        Exam e = inRooms(exam(big, 1, 1), r40, r35);
        assertTrue(capacity.isSatisfied(e, list()));
        assertTrue(capacity.validateAll(list(e)).isEmpty());
    }

    @Test
    void insufficientCapacityIsReported() {
        Exam e = inRooms(exam(bigCourse("BIG", 70), 1, 1), room("C-101", 40));
        assertFalse(capacity.isSatisfied(e, list()));
        assertEquals(ConstraintType.CLASSROOM_CAPACITY, capacity.validateAll(list(e)).get(0).getType());
    }

    @Test
    void examWithoutRoomsPassesIncrementalCheckButFailsFullValidation() {
        Exam e = exam(math, 1, 1);
        assertTrue(capacity.isSatisfied(e, list()));
        assertEquals(1, capacity.validateAll(list(e)).size());
    }

    @Test
    void roomIsBlockedForAllSlotsOfMultiSlotExam() {
        Classroom r = room("C-101", 50);
        Exam a = inRooms(exam(phys, 1, 1), r);  // slots 1-2 in C-101
        Exam b = inRooms(exam(art, 1, 2), r);   // slot 2 in C-101
        Exam c = inRooms(exam(art, 1, 3), r);   // slot 3 is free again
        assertFalse(capacity.isClassroomAvailable(r, 1, 2, 2, list(a)));
        assertFalse(capacity.isSatisfied(b, list(a)));
        assertTrue(capacity.isSatisfied(c, list(a)));
        List<ConstraintViolation> v = capacity.validateAll(list(a, b));
        assertEquals(1, v.size());
        assertEquals(ConstraintType.CLASSROOM_CONFLICT, v.get(0).getType());
        assertEquals("C-101", v.get(0).getClassroomId());
    }

    @Test
    void sameRoomOnDifferentDaysIsFine() {
        Classroom r = room("C-101", 50);
        Exam a = inRooms(exam(math, 1, 1), r);
        Exam b = inRooms(exam(art, 2, 1), r);
        assertTrue(capacity.isSatisfied(b, list(a)));
    }

    private static Course bigCourse(String code, int size) {
        String[] ids = new String[size];
        for (int i = 0; i < size; i++) {
            ids[i] = code + "-s" + i;
        }
        return course(code, 60, ids);
    }
}

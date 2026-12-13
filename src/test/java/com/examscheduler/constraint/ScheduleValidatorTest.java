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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** End-to-end checks of the ScheduleValidator facade. 60-minute slots, 4 slots per day. */
public class ScheduleValidatorTest {

    private ScheduleValidator validator;
    private Classroom r101;
    private Classroom r102;
    private Course math;  // s1, s2   60 min
    private Course phys;  // s1, s3   90 min -> 2 slots
    private Course chem;  // s2, s3   60 min
    private Course bio;   // s1       60 min

    @BeforeEach
    void setUp() {
        validator = new ScheduleValidator(60, 4);
        r101 = room("C-101", 40);
        r102 = room("C-102", 35);
        math = course("MATH101", 60, "s1", "s2");
        phys = course("PHYS101", 90, "s1", "s3");
        chem = course("CHEM101", 60, "s2", "s3");
        bio = course("BIO101", 60, "s1");
    }

    @Test
    void testValidCompleteSchedulePassesValidation() {
        List<Exam> schedule = list(
                inRooms(exam(math, 1, 1), r101),
                inRooms(exam(phys, 1, 3), r101),  // slots 3-4, s1 has slot 2 free
                inRooms(exam(chem, 2, 1), r101),
                inRooms(exam(bio, 2, 3), r102));
        ValidationReport report = validator.validateSchedule(schedule);
        assertTrue(report.isValid(), report.toString());
        assertTrue(report.getViolations().isEmpty());
    }

    @Test
    void testInvalidScheduleReturnsAllViolations() {
        Course art = course("ART101", 60, "s9");
        List<Exam> schedule = list(
                inRooms(exam(math, 1, 1), r101),
                inRooms(exam(bio, 1, 2), r102),   // s1 back-to-back with MATH  -> CONSECUTIVE_SLOT
                inRooms(exam(chem, 1, 1), r102),  // s2 same slot as MATH       -> STUDENT_OVERLAP
                inRooms(exam(phys, 1, 4), r101),  // 2 slots from slot 4        -> EXAM_DURATION_SLOT
                inRooms(exam(art, 1, 1), r101));  // C-101 used by MATH at slot 1 -> CLASSROOM_CONFLICT
        ValidationReport report = validator.validateSchedule(schedule);

        assertFalse(report.isValid());
        assertFalse(report.getViolationsOfType(ConstraintType.STUDENT_OVERLAP).isEmpty());
        assertFalse(report.getViolationsOfType(ConstraintType.CONSECUTIVE_SLOT).isEmpty());
        assertFalse(report.getViolationsOfType(ConstraintType.EXAM_DURATION_SLOT).isEmpty());
        assertFalse(report.getViolationsOfType(ConstraintType.CLASSROOM_CONFLICT).isEmpty());
        assertFalse(report.getViolationsOfType(ConstraintType.MAX_EXAMS_PER_DAY).isEmpty()); // s1: MATH, BIO, PHYS
    }

    @Test
    void canAssignAcceptsValidPlacementAndRejectsInvalidOnes() {
        List<Exam> placed = list(inRooms(exam(math, 1, 1), r101));

        assertTrue(validator.canAssign(exam(bio, 1, 3), placed));   // gap at slot 2
        assertTrue(validator.canAssign(exam(bio, 2, 1), placed));   // other day

        assertEquals(ConstraintType.STUDENT_OVERLAP,
                validator.firstFailingConstraint(exam(bio, 1, 1), placed));
        assertEquals(ConstraintType.CONSECUTIVE_SLOT,
                validator.firstFailingConstraint(exam(bio, 1, 2), placed));
        assertEquals(ConstraintType.EXAM_DURATION_SLOT,
                validator.firstFailingConstraint(exam(phys, 2, 4), placed));
        assertNull(validator.firstFailingConstraint(exam(bio, 1, 4), placed));
    }

    @Test
    void canAssignRejectsThirdExamOfTheDay() {
        Course extra = course("HIST101", 60, "s1");
        List<Exam> placed = list(exam(math, 1, 1), exam(bio, 1, 3));
        // 6 slots per day so the only problem is the daily limit
        ScheduleValidator wideDay = new ScheduleValidator(60, 6);
        assertEquals(ConstraintType.MAX_EXAMS_PER_DAY,
                wideDay.firstFailingConstraint(exam(extra, 1, 5), placed));
    }

    @Test
    void requiredSlotsHelperUsesCeiling() {
        assertEquals(2, validator.calculateRequiredSlots(90));
        assertEquals(5, validator.getConstraints().size());
    }
}

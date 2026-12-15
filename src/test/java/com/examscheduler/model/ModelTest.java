package com.examscheduler.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelTest {
    @Test
    void studentEqualityUsesId() {
        Set<Student> set = new HashSet<>();
        set.add(new Student("S1"));
        set.add(new Student(" S1 "));
        assertEquals(1, set.size());
        assertThrows(IllegalArgumentException.class, () -> new Student(" "));
    }

    @Test
    void classroomCanFit() {
        Classroom c = new Classroom("C-101", 40);
        assertTrue(c.canFit(40));
        assertFalse(c.canFit(41));
        assertThrows(IllegalArgumentException.class, () -> new Classroom("X", 0));
    }

    @Test
    void courseIgnoresDuplicateStudentsAndIsReadOnly() {
        Course c = new Course("SE302", 90);
        assertFalse(c.isValid());
        c.addStudent(new Student("S1"));
        c.addStudent(new Student("S1"));
        c.addStudent(new Student("S2"));
        assertEquals(2, c.getStudentCount());
        assertTrue(c.hasStudent("S2"));
        assertTrue(c.isValid());
        List<Student> view = c.getStudents();
        assertThrows(UnsupportedOperationException.class, () -> view.add(new Student("S3")));
        assertThrows(IllegalArgumentException.class, () -> new Course("X", -30));
    }

    @Test
    void examSlotsAndClassrooms() {
        Course se = new Course("SE302", 90);
        se.addStudent(new Student("S1"));
        Exam e = new Exam(se, 2);
        assertFalse(e.isScheduled());
        e.assignTime(1, 3);
        assertTrue(e.isScheduled());
        assertEquals(4, e.getEndSlot());
        assertTrue(e.occupiesSlot(1, 3));
        assertTrue(e.occupiesSlot(1, 4));
        assertFalse(e.occupiesSlot(1, 5));
        assertFalse(e.occupiesSlot(2, 3));

        e.clearAssignment();
        assertFalse(e.isScheduled());
        assertTrue(e.getClassroomAssignments().isEmpty());
    }

    @Test
    void examCommonStudent() {
        Course a = new Course("A", 60);
        Course b = new Course("B", 60);
        Course c = new Course("C", 60);
        a.addStudent(new Student("S1"));
        b.addStudent(new Student("S1"));
        c.addStudent(new Student("S2"));
        assertTrue(new Exam(a, 1).hasCommonStudent(new Exam(b, 1)));
        assertFalse(new Exam(a, 1).hasCommonStudent(new Exam(c, 1)));
    }
}

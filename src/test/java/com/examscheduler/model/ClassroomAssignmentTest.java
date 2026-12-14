package com.examscheduler.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for classroom assignments, student lookup
 * and protection of the assigned student list.
 */
public class ClassroomAssignmentTest {

    private Classroom classroom;
    private Student student1;
    private Student student2;
    private List<Student> students;
    private ClassroomAssignment assignment;

    @BeforeEach
    void setUp() {
        classroom = new Classroom("C101", 40);

        student1 = new FakeStudent("STD001");
        student2 = new FakeStudent("STD002");

        students = new ArrayList<>();
        students.add(student1);
        students.add(student2);

        assignment = new ClassroomAssignment(
                classroom, students
        );
    }

    @Test
    void assignedClassroomIsReturned() {
        assertSame(classroom, assignment.getClassroom());
    }

    @Test
    void assignedStudentsAreReturned() {
        assertEquals(students, assignment.getStudents());
    }

    @Test
    void studentCountIsCorrect() {
        assertEquals(2, assignment.getStudentCount());
    }

    @Test
    void assignedStudentIsFound() {
        assertTrue(assignment.containsStudent("STD001"));
        assertTrue(assignment.containsStudent("STD002"));
    }

    @Test
    void unassignedStudentIsNotFound() {
        assertFalse(assignment.containsStudent("STD999"));
    }

    @Test
    void emptyAssignmentHasZeroStudents() {
        ClassroomAssignment emptyAssignment =
                new ClassroomAssignment(classroom, List.of());

        assertEquals(0, emptyAssignment.getStudentCount());
        assertTrue(emptyAssignment.getStudents().isEmpty());
    }

    @Test
    void emptyAssignmentDoesNotContainStudent() {
        ClassroomAssignment emptyAssignment =
                new ClassroomAssignment(classroom, List.of());

        assertFalse(emptyAssignment.containsStudent("STD001"));
    }

    @Test
    void addingToOriginalListDoesNotChangeAssignment() {
        students.add(new FakeStudent("STD003"));

        assertEquals(2, assignment.getStudentCount());
        assertFalse(assignment.containsStudent("STD003"));
    }

    @Test
    void removingFromOriginalListDoesNotChangeAssignment() {
        students.remove(0);

        assertEquals(2, assignment.getStudentCount());
        assertTrue(assignment.containsStudent("STD001"));
    }

    @Test
    void returnedStudentListCannotBeModified() {
        assertThrows(UnsupportedOperationException.class,
                () -> assignment.getStudents().add(
                        new FakeStudent("STD003")));

        assertThrows(UnsupportedOperationException.class,
                () -> assignment.getStudents().remove(0));

        assertEquals(2, assignment.getStudentCount());
    }
}
package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.model.Course;
import com.examscheduler.model.Student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class StudentAllocatorTest {

    private StudentAllocator allocator;
    private Classroom classroom1;
    private Classroom classroom2;
    private Classroom classroom3;

    @BeforeEach
    void setUp() {
        allocator = new StudentAllocator();

        classroom1 = new Classroom("C101", 20);
        classroom2 = new Classroom("C102", 30);
        classroom3 = new Classroom("C103", 70);
    }

    /**
     * Creates a course with the specified number of students.
     */
    private Course createCourse(int studentCount) {
        Course course = new Course("CE301", 60);

        for (int i = 1; i <= studentCount; i++) {
            course.addStudent(
                    new Student(String.format("STD%03d", i)));
        }

        return course;
    }

    @Test
    void allStudentsAreAssignedToSingleClassroom() {
        Course course = createCourse(15);

        List<ClassroomAssignment> assignments =
                allocator.assignStudents(
                        course, List.of(classroom1));

        assertEquals(1, assignments.size());
        assertEquals(15, assignments.get(0).getStudentCount());
        assertEquals(classroom1, assignments.get(0).getClassroom());
    }

    @Test
    void studentsAreDistributedAcrossMultipleClassrooms() {
        Course course = createCourse(45);

        List<ClassroomAssignment> assignments =
                allocator.assignStudents(
                        course, List.of(classroom1, classroom2));

        assertEquals(2, assignments.size());
        assertEquals(20, assignments.get(0).getStudentCount());
        assertEquals(25, assignments.get(1).getStudentCount());
    }

    @Test
    void classroomCapacityIsNotExceeded() {
        Course course = createCourse(100);

        List<ClassroomAssignment> assignments =
                allocator.assignStudents(
                        course,
                        List.of(classroom1, classroom2, classroom3));

        for (ClassroomAssignment assignment : assignments) {
            assertTrue(
                    assignment.getStudentCount()
                            <= assignment.getClassroom().getCapacity());
        }
    }

    @Test
    void noStudentIsLeftUnassigned() {
        Course course = createCourse(45);

        List<ClassroomAssignment> assignments =
                allocator.assignStudents(
                        course, List.of(classroom1, classroom2));

        List<Student> assignedStudents = new ArrayList<>();

        for (ClassroomAssignment assignment : assignments) {
            assignedStudents.addAll(assignment.getStudents());
        }

        assertEquals(course.getStudentCount(), assignedStudents.size());
        assertEquals(
                new HashSet<>(course.getStudents()),
                new HashSet<>(assignedStudents));
    }

    @Test
    void noStudentIsAssignedTwice() {
        Course course = createCourse(100);

        List<ClassroomAssignment> assignments =
                allocator.assignStudents(
                        course,
                        List.of(classroom1, classroom2, classroom3));

        Set<String> assignedStudentIds = new HashSet<>();

        for (ClassroomAssignment assignment : assignments) {
            for (Student student : assignment.getStudents()) {
                assertTrue(
                        assignedStudentIds.add(student.getStudentId()));
            }
        }

        assertEquals(100, assignedStudentIds.size());
    }

    @Test
    void exactTotalCapacityIsAccepted() {
        Course course = createCourse(50);

        List<ClassroomAssignment> assignments =
                allocator.assignStudents(
                        course, List.of(classroom1, classroom2));

        assertEquals(2, assignments.size());
        assertEquals(20, assignments.get(0).getStudentCount());
        assertEquals(30, assignments.get(1).getStudentCount());
    }

    @Test
    void insufficientCapacityIsRejected() {
        Course course = createCourse(51);

        assertThrows(
                IllegalArgumentException.class,
                () -> allocator.assignStudents(
                        course, List.of(classroom1, classroom2)));
    }

    @Test
    void duplicateClassroomIsRejected() {
        Course course = createCourse(30);

        Classroom duplicate = new Classroom("C101", 20);

        assertThrows(
                IllegalArgumentException.class,
                () -> allocator.assignStudents(
                        course, List.of(classroom1, duplicate)));
    }

    @Test
    void emptyClassroomListIsRejected() {
        Course course = createCourse(10);

        assertThrows(
                IllegalArgumentException.class,
                () -> allocator.assignStudents(course, List.of()));
    }

    @Test
    void courseWithoutStudentsReturnsEmptyAssignments() {
        Course course = createCourse(0);

        List<ClassroomAssignment> assignments =
                allocator.assignStudents(
                        course, List.of(classroom1));

        assertTrue(assignments.isEmpty());
    }

    @Test
    void unnecessaryEmptyAssignmentsAreNotCreated() {
        Course course = createCourse(15);

        List<ClassroomAssignment> assignments =
                allocator.assignStudents(
                        course,
                        List.of(classroom1, classroom2, classroom3));

        assertEquals(1, assignments.size());
        assertEquals(15, assignments.get(0).getStudentCount());
    }

    @Test
    void originalStudentListIsNotModified() {
        Course course = createCourse(45);

        List<Student> originalStudents =
                new ArrayList<>(course.getStudents());

        allocator.assignStudents(
                course, List.of(classroom1, classroom2));

        assertEquals(originalStudents, course.getStudents());
    }
}

package com.examscheduler.model;

import java.util.List;

/**
 * Represents the assignment of students to a classroom
 * for a particular exam.
 */
public class ClassroomAssignment {

    /** The classroom assigned to the students. */
    private final Classroom classroom;

    /** The students assigned to the classroom. */
    private final List<Student> students;

    /**
     * Creates a classroom assignment with the given
     * classroom and students.
     *
     * @param classroom the assigned classroom
     * @param students the students assigned to the classroom
     */
    public ClassroomAssignment(Classroom classroom, List<Student> students) {
        this.classroom = classroom;
        this.students = List.copyOf(students);
    }

    /**
     * Returns the assigned classroom.
     *
     * @return the assigned classroom
     */
    public Classroom getClassroom() {
        return classroom;
    }

    /**
     * Returns the list of assigned students.
     *
     * @return the list of assigned students
     */
    public List<Student> getStudents() {
        return students;
    }

    /**
     * Returns the number of students assigned to the classroom.
     *
     * @return the number of assigned students
     */
    public int getStudentCount() {
        return students.size();
    }

    /**
     * Checks whether a student is assigned to this classroom.
     *
     * @param studentId the ID of the student to search for
     * @return true if the student is assigned, false otherwise
     */
    public boolean containsStudent(String studentId) {

        // Search for a student with the given ID.
        for (Student student : students) {
            if (student.getStudentId().equals(studentId)) {
                return true;
            }
        }

        return false;
    }
}
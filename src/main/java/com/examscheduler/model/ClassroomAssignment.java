package com.examscheduler.model;

import java.util.List;

public class ClassroomAssignment {

    private final Classroom classroom;
    private final List<Student> students;

    public ClassroomAssignment(Classroom classroom, List<Student> students) {
        this.classroom = classroom;
        this.students = students;
    }

    public Classroom getClassroom() {
        throw new UnsupportedOperationException();
    }

    public List<Student> getStudents() {
        throw new UnsupportedOperationException();
    }

    public int getStudentCount() {
        throw new UnsupportedOperationException();
    }

    public boolean containsStudent(String studentId) {
        throw new UnsupportedOperationException();
    }
}

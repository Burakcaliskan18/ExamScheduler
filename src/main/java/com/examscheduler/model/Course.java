package com.examscheduler.model;

import java.util.List;

public class Course {
    private String courseCode;
    private int examDurationMinutes;
    private List<Student> students;

    public Course(String courseCode, int examDurationMinutes) {
    }

    public String getCourseCode() {
        return null;
    }

    public int getExamDurationMinutes() {
        return 0;
    }

    public List<Student> getStudents() {
        return null;
    }

    public int getStudentCount() {
        return 0;
    }

    public void addStudent(Student student) {
    }

    public boolean hasStudent(String studentId) {
        return false;
    }

    public boolean isValid() {
        return false;
    }

    @Override
    public boolean equals(Object other) {
        return false;
    }

    @Override
    public int hashCode() {
        return 0;
    }

    @Override
    public String toString() {
        return null;
    }
}

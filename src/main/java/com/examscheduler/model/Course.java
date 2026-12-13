package com.examscheduler.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class Course {
    private final String courseCode;
    private int examDurationMinutes;
    private final List<Student> students = new ArrayList<>();
    private final Set<String> studentIds = new HashSet<>();

    public Course(String courseCode, int examDurationMinutes) {
        if (courseCode == null || courseCode.trim().isEmpty()) {
            throw new IllegalArgumentException("Course code must not be empty");
        }

        if (examDurationMinutes <= 0) {
            throw new IllegalArgumentException("Exam duration must be positive: " + examDurationMinutes);
        }

        this.courseCode = courseCode.trim();
        this.examDurationMinutes = examDurationMinutes;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public int getExamDurationMinutes() {
        return examDurationMinutes;
    }

    public void setExamDurationMinutes(int examDurationMinutes) {
        if (examDurationMinutes <= 0) {
            throw new IllegalArgumentException("Exam duration must be positive: " + examDurationMinutes);
        }

        this.examDurationMinutes = examDurationMinutes;
    }

    public List<Student> getStudents() {
        return Collections.unmodifiableList(students);
    }

    public int getStudentCount() {
        return students.size();
    }

    public void addStudent(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Student must not be null");
        }

        if (studentIds.add(student.getStudentId())) {
            students.add(student);
        }
    }

    public boolean hasStudent(String studentId) {
        return studentId != null && studentIds.contains(studentId.trim());
    }

    public boolean isValid() {
        return !courseCode.isEmpty() && examDurationMinutes > 0 && !students.isEmpty();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (!(other instanceof Course)) {
            return false;
        }

        return Objects.equals(courseCode, ((Course) other).getCourseCode());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(courseCode);
    }

    @Override
    public String toString() {
        return courseCode;
    }
}

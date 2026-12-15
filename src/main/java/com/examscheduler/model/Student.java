package com.examscheduler.model;

import java.util.Objects;

public class Student {
    private final String studentId;

    public Student(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student id must not be empty");
        }

        this.studentId = studentId.trim();
    }

    public String getStudentId() {
        return studentId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (!(other instanceof Student)) {
            return false;
        }

        return Objects.equals(studentId, ((Student) other).getStudentId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(studentId);
    }

    @Override
    public String toString() {
        return studentId;
    }
}

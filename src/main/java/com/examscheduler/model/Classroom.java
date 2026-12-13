package com.examscheduler.model;

import java.util.Objects;

public class Classroom {
    private final String classroomId;
    private final int capacity;

    public Classroom(String classroomId, int capacity) {
        if (classroomId == null || classroomId.trim().isEmpty()) {
            throw new IllegalArgumentException("Classroom id must not be empty");
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException("Classroom capacity must be positive: " + capacity);
        }

        this.classroomId = classroomId.trim();
        this.capacity = capacity;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean canFit(int studentCount) {
        return studentCount >= 0 && studentCount <= capacity;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (!(other instanceof Classroom)) {
            return false;
        }

        return Objects.equals(classroomId, ((Classroom) other).getClassroomId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(classroomId);
    }

    @Override
    public String toString() {
        return classroomId + " (" + capacity + ")";
    }
}

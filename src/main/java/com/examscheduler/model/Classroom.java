package com.examscheduler.model;

public class Classroom {
    private String classroomId;
    private int capacity;

    public Classroom(String classroomId, int capacity) {
    }

    public String getClassroomId() {
        return null;
    }

    public int getCapacity() {
        return 0;
    }

    public boolean canFit(int studentCount) {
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

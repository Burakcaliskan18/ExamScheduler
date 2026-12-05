package com.examscheduler.model;

import java.util.List;

public class Exam {
    private Course course;
    private int day;
    private int startSlot;
    private int requiredSlots;
    private List<ClassroomAssignment> classroomAssignments;

    public Exam(Course course, int requiredSlots) {
    }

    public Course getCourse() {
        return null;
    }

    public int getDay() {
        return 0;
    }

    public int getStartSlot() {
        return 0;
    }

    public int getEndSlot() {
        return 0;
    }

    public int getRequiredSlots() {
        return 0;
    }

    public List<ClassroomAssignment> getClassroomAssignments() {
        return null;
    }

    public void assignTime(int day, int startSlot) {
    }

    public void assignClassrooms(List<ClassroomAssignment> classroomAssignments) {
    }

    public boolean hasStudent(String studentId) {
        return false;
    }

    public boolean usesClassroom(String classroomId) {
        return false;
    }

    public boolean occupiesSlot(int day, int slot) {
        return false;
    }

    public boolean isScheduled() {
        return false;
    }

    public int getStudentCount() {
        return 0;
    }

    public boolean hasCommonStudent(Exam other) {
        return false;
    }

    @Override
    public String toString() {
        return null;
    }
}

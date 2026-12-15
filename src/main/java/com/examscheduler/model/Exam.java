package com.examscheduler.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Exam {
    private final Course course;
    private int day;
    private int startSlot;
    private final int requiredSlots;

    private List<ClassroomAssignment> classroomAssignments = new ArrayList<>();

    public Exam(Course course, int requiredSlots) {
        if (course == null) {
            throw new IllegalArgumentException("Course must not be null");
        }

        if (requiredSlots <= 0) {
            throw new IllegalArgumentException("Required slots must be positive: " + requiredSlots);
        }

        this.course = course;
        this.requiredSlots = requiredSlots;
    }

    public Course getCourse() {
        return course;
    }

    public int getDay() {
        return day;
    }

    public int getStartSlot() {
        return startSlot;
    }

    public int getEndSlot() {
        return isScheduled() ? startSlot + requiredSlots - 1 : 0;
    }

    public int getRequiredSlots() {
        return requiredSlots;
    }

    public List<ClassroomAssignment> getClassroomAssignments() {
        return Collections.unmodifiableList(classroomAssignments);
    }

    public void assignTime(int day, int startSlot) {
        if (day < 0 || startSlot < 0) {
            throw new IllegalArgumentException("Day and slot must not be negative: " + day + ", " + startSlot);
        }

        this.day = day;
        this.startSlot = startSlot;
    }

    public void assignClassrooms(List<ClassroomAssignment> classroomAssignments) {
        this.classroomAssignments = classroomAssignments == null
                ? new ArrayList<>()
                : new ArrayList<>(classroomAssignments);
    }

    public void clearAssignment() {
        this.day = 0;
        this.startSlot = 0;
        this.classroomAssignments = new ArrayList<>();
    }

    public boolean hasStudent(String studentId) {
        return course.hasStudent(studentId);
    }

    public boolean usesClassroom(String classroomId) {
        if (classroomId == null) {
            return false;
        }

        String id = classroomId.trim();
        for (ClassroomAssignment a : classroomAssignments) {
            if (a.getClassroom().getClassroomId().equals(id)) {
                return true;
            }
        }

        return false;
    }

    public boolean occupiesSlot(int day, int slot) {
        return isScheduled() && this.day == day && slot >= startSlot && slot <= getEndSlot();
    }

    public boolean isScheduled() {
        return day >= 1 && startSlot >= 1;
    }

    public int getStudentCount() {
        return course.getStudentCount();
    }

    public boolean hasCommonStudent(Exam other) {
        if (other == null) {
            return false;
        }

        List<Student> mine = course.getStudents();
        List<Student> theirs = other.getCourse().getStudents();
        List<Student> smaller = mine.size() <= theirs.size() ? mine : theirs;
        Exam larger = smaller == mine ? other : this;
        Set<String> checked = new HashSet<>();
        for (Student s : smaller) {
            if (checked.add(s.getStudentId()) && larger.hasStudent(s.getStudentId())) {
                return true;
            }
        }

        return false;
    }

    @Override
    public String toString() {
        if (!isScheduled()) {
            return course.getCourseCode() + " (not scheduled)";
        }

        return course.getCourseCode() + " (day " + day + ", slots " + startSlot + "-" + getEndSlot() + ")";
    }
}

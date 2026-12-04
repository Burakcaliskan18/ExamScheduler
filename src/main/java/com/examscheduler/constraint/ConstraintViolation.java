package com.examscheduler.constraint;

public class ConstraintViolation {
    private ConstraintType type;
    private String courseCode;
    private String studentId;
    private String classroomId;
    private int day;
    private int slot;
    private String message;

    public ConstraintViolation(ConstraintType type, String message) {
    }

    public ConstraintType getType() {
        return null;
    }

    public String getCourseCode() {
        return null;
    }

    public String getStudentId() {
        return null;
    }

    public String getClassroomId() {
        return null;
    }

    public int getDay() {
        return 0;
    }

    public int getSlot() {
        return 0;
    }

    public String getMessage() {
        return null;
    }
}
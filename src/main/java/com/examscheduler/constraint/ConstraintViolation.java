package com.examscheduler.constraint;

/**
 * One broken hard constraint, with as much context as is known.
 * Unknown text fields are {@code null}; unknown day/slot are {@code 0}.
 */
public class ConstraintViolation {
    private final ConstraintType type;
    private final String courseCode;
    private final String studentId;
    private final String classroomId;
    private final int day;
    private final int slot;
    private final String message;

    public ConstraintViolation(ConstraintType type, String message) {
        this(type, null, null, null, 0, 0, message);
    }

    public ConstraintViolation(ConstraintType type, String courseCode, String studentId,
                               String classroomId, int day, int slot, String message) {
        this.type = type;
        this.courseCode = courseCode;
        this.studentId = studentId;
        this.classroomId = classroomId;
        this.day = day;
        this.slot = slot;
        this.message = message;
    }

    public ConstraintType getType() {
        return type;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public int getDay() {
        return day;
    }

    public int getSlot() {
        return slot;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        return "[" + type + "] " + message;
    }
}

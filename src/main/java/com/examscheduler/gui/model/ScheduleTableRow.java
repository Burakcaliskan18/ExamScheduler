package com.examscheduler.gui.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Represents a single row in the schedule table.
 *
 * Each row contains the date, time, course, classroom,
 * and student count of a scheduled exam classroom assignment.
 *
 * This class is used only for GUI display purposes.
 */
public final class ScheduleTableRow {

    private final int day;

    private final LocalDate date;

    private final String slot;

    private final int slotOrder;

    private final LocalTime startTime;

    private final LocalTime endTime;

    private final String courseCode;

    private final String classroomId;

    private final int studentCount;

    public ScheduleTableRow(
            int day,
            LocalDate date,
            String slot,
            int slotOrder,
            LocalTime startTime,
            LocalTime endTime,
            String courseCode,
            String classroomId,
            int studentCount) {

        if (day <= 0) {

            throw new IllegalArgumentException(
                    "Exam day must be positive."
            );
        }

        if (studentCount < 0) {

            throw new IllegalArgumentException(
                    "Student count cannot be negative."
            );
        }

        this.day = day;

        this.date = Objects.requireNonNull(date);

        if (slotOrder <= 0) {

            throw new IllegalArgumentException(
                    "Slot order must be positive."
            );
        }

        this.slot = Objects.requireNonNull(slot);

        this.slotOrder = slotOrder;

        this.startTime =
                Objects.requireNonNull(startTime);

        this.endTime =
                Objects.requireNonNull(endTime);

        this.courseCode =
                Objects.requireNonNull(courseCode);

        this.classroomId =
                Objects.requireNonNull(classroomId);

        this.studentCount = studentCount;
    }

    // Getters

    public int getDay() {

        return day;
    }

    public LocalDate getDate() {

        return date;
    }
    public String getSlot() {

        return slot;
    }

    public int getSlotOrder() {

        return slotOrder;
    }

    public LocalTime getStartTime() {

        return startTime;
    }

    public LocalTime getEndTime() {

        return endTime;
    }

    public String getCourseCode() {

        return courseCode;
    }

    public String getClassroomId() {

        return classroomId;
    }

    public int getStudentCount() {

        return studentCount;
    }
}

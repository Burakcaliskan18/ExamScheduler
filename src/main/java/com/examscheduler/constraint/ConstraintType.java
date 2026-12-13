package com.examscheduler.constraint;

/**
 * The hard constraints every generated schedule must satisfy (SRS 2.2.1.3 - 2.2.1.9).
 */
public enum ConstraintType {
    /** SRS 2.2.1.4 - a student cannot sit two exams whose slots overlap. */
    STUDENT_OVERLAP,
    /** SRS 2.2.1.5 - at least one free slot between two exams of a student on the same day. */
    CONSECUTIVE_SLOT,
    /** SRS 2.2.1.6 - at most two exams per student per day. */
    MAX_EXAMS_PER_DAY,
    /** SRS 2.2.1.2 / 2.2.1.3 - required slots = ceil(duration / slotDuration), all within one day. */
    EXAM_DURATION_SLOT,
    /** SRS 2.2.1.7 - total classroom capacity covers all registered students. */
    CLASSROOM_CAPACITY,
    /** SRS 2.2.1.8 / 2.2.1.9 - a classroom hosts at most one exam during any occupied slot. */
    CLASSROOM_CONFLICT
}

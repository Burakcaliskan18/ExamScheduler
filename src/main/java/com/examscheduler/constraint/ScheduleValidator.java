package com.examscheduler.constraint;

import com.examscheduler.model.Exam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Facade over all hard constraints.
 *
 *  - {@link #canAssign}: fast incremental check used by the schedulers (Dev 2) before placing an exam.
 *  - {@link #validateSchedule}: full check of a finished schedule, returns every violation.
 *
 * All five hard constraints are registered by the constructor; extra ones can be added.
 */
public class ScheduleValidator {
    private final List<Constraint> constraints = new ArrayList<>();
    private final ExamDurationSlotConstraint durationConstraint;

    public ScheduleValidator(int slotDurationMinutes, int slotsPerDay) {
        // Cheapest checks first so canAssign() fails fast.
        durationConstraint = new ExamDurationSlotConstraint(slotDurationMinutes, slotsPerDay);
        constraints.add(durationConstraint);
        constraints.add(new StudentOverlapConstraint());
        constraints.add(new ConsecutiveSlotConstraint());
        constraints.add(new MaxExamsPerDayConstraint());
        constraints.add(new ClassroomCapacityConstraint());
    }

    public void addConstraint(Constraint constraint) {
        if (constraint != null) {
            constraints.add(constraint);
        }
    }

    public List<Constraint> getConstraints() {
        return Collections.unmodifiableList(constraints);
    }

    /** Convenience for the scheduler: ceil(examDuration / slotDuration). */
    public int calculateRequiredSlots(int examDurationMinutes) {
        return durationConstraint.calculateRequiredSlots(examDurationMinutes);
    }

    /** True when the candidate (already given a day/start slot) breaks no hard constraint. */
    public boolean canAssign(Exam candidateExam, List<Exam> scheduledExams) {
        for (Constraint c : constraints) {
            if (!c.isSatisfied(candidateExam, scheduledExams)) {
                return false;
            }
        }
        return true;
    }

    /** Like canAssign but tells which constraint failed first, or null when all pass. Handy for debugging. */
    public ConstraintType firstFailingConstraint(Exam candidateExam, List<Exam> scheduledExams) {
        for (Constraint c : constraints) {
            if (!c.isSatisfied(candidateExam, scheduledExams)) {
                return c.getType();
            }
        }
        return null;
    }

    public ValidationReport validateSchedule(List<Exam> scheduledExams) {
        ValidationReport report = new ValidationReport();
        for (Constraint c : constraints) {
            report.addViolations(c.validateAll(scheduledExams));
        }
        return report;
    }
}

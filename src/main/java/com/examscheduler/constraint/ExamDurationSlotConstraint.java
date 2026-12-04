package com.examscheduler.constraint;

import com.examscheduler.model.Exam;
import java.util.List;

public class ExamDurationSlotConstraint implements Constraint {
    private int slotDurationMinutes;
    private int slotsPerDay;

    public ExamDurationSlotConstraint(int slotDurationMinutes, int slotsPerDay) {
    }

    public int calculateRequiredSlots(int examDurationMinutes) {
        return 0;
    }

    public boolean areSlotsConsecutiveAndWithinDay(int startSlot, int requiredSlots) {
        return false;
    }

    @Override
    public ConstraintType getType() {
        return null;
    }

    @Override
    public boolean isSatisfied(Exam candidateExam, List<Exam> scheduledExams) {
        return false;
    }

    @Override
    public List<ConstraintViolation> validateAll(List<Exam> scheduledExams) {
        return null;
    }
}
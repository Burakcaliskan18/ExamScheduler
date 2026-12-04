package com.examscheduler.constraint;

import com.examscheduler.model.Exam;
import java.util.List;

public class StudentOverlapConstraint implements Constraint {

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

    public boolean hasOverlappingSlots(Exam exam1, Exam exam2) {
        return false;
    }
}
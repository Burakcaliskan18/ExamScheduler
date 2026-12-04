package com.examscheduler.constraint;

import com.examscheduler.model.Exam;
import java.util.List;

public interface Constraint {
    ConstraintType getType();
    boolean isSatisfied(Exam candidateExam, List<Exam> scheduledExams);
    List<ConstraintViolation> validateAll(List<Exam> scheduledExams);
}
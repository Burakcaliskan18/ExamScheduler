package com.examscheduler.constraint;

import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;
import java.util.List;

public class MaxExamsPerDayConstraint implements Constraint {
    private static final int MAX_DAILY_EXAMS = 2;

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

    public int countStudentExamsOnDay(Student student, int day, List<Exam> scheduledExams) {
        return 0;
    }
}
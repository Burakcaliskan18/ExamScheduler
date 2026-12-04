package com.examscheduler.constraint;

import com.examscheduler.model.Exam;
import java.util.List;

public class ScheduleValidator {
    private List<Constraint> constraints;

    public ScheduleValidator(int slotDurationMinutes, int slotsPerDay) {
    }

    public void addConstraint(Constraint constraint) {
    }

    public boolean canAssign(Exam candidateExam, List<Exam> scheduledExams) {
        return false;
    }

    public ValidationReport validateSchedule(List<Exam> scheduledExams) {
        return null;
    }
}
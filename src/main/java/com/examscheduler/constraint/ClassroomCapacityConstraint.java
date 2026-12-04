package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Exam;
import java.util.List;

public class ClassroomCapacityConstraint implements Constraint {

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

    public boolean hasSufficientCapacity(int studentCount, List<Classroom> assignedClassrooms) {
        return false;
    }

    public boolean isClassroomAvailable(Classroom classroom, int day, int startSlot, int endSlot, List<Exam> scheduledExams) {
        return false;
    }
}
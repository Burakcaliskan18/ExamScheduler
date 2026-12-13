package com.examscheduler.constraint;

import com.examscheduler.model.Exam;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * SRS 2.2.1.4: a student cannot take two exams whose occupied slots overlap.
 * Every occupied slot of a multi-slot exam is checked.
 */
public class StudentOverlapConstraint implements Constraint {

    @Override
    public ConstraintType getType() {
        return ConstraintType.STUDENT_OVERLAP;
    }

    @Override
    public boolean isSatisfied(Exam candidateExam, List<Exam> scheduledExams) {
        for (Exam other : ExamUtils.others(candidateExam, scheduledExams)) {
            if (hasOverlappingSlots(candidateExam, other)
                    && !ExamUtils.commonStudents(candidateExam, other).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<ConstraintViolation> validateAll(List<Exam> scheduledExams) {
        List<ConstraintViolation> violations = new ArrayList<>();
        if (scheduledExams == null) {
            return violations;
        }
        for (int i = 0; i < scheduledExams.size(); i++) {
            for (int j = i + 1; j < scheduledExams.size(); j++) {
                Exam a = scheduledExams.get(i);
                Exam b = scheduledExams.get(j);
                if (!hasOverlappingSlots(a, b)) {
                    continue;
                }
                Set<String> common = ExamUtils.commonStudents(a, b);
                for (String studentId : common) {
                    violations.add(new ConstraintViolation(getType(),
                            ExamUtils.courseCode(a), studentId, null,
                            a.getDay(), Math.max(ExamUtils.startSlot(a), ExamUtils.startSlot(b)),
                            "Student " + studentId + " has overlapping exams "
                                    + ExamUtils.describe(a) + " and " + ExamUtils.describe(b) + "."));
                }
            }
        }
        return violations;
    }

    /** True when both exams are on the same day and share at least one slot. */
    public boolean hasOverlappingSlots(Exam exam1, Exam exam2) {
        return ExamUtils.slotsOverlap(exam1, exam2);
    }
}

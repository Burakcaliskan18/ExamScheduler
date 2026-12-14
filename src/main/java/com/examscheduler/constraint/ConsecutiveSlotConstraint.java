package com.examscheduler.constraint;

import com.examscheduler.model.Exam;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * SRS 2.2.1.5 (customer hard rule): a student must have at least one free slot
 * between two different exams on the same day. For a multi-slot exam the gap is
 * measured from its LAST occupied slot.
 *
 * Example with exam A on slots 1-2: an exam starting at slot 3 is rejected,
 * one starting at slot 4 is allowed. Exams on different days never conflict here
 * (the last slot of a day and the first slot of the next day are not consecutive).
 *
 * Note: overlapping exams also fail this rule; they are additionally reported
 * by {@link StudentOverlapConstraint}.
 */
public class ConsecutiveSlotConstraint implements Constraint {

    @Override
    public ConstraintType getType() {
        return ConstraintType.CONSECUTIVE_SLOT;
    }

    @Override
    public boolean isSatisfied(Exam candidateExam, List<Exam> scheduledExams) {
        for (Exam other : ExamUtils.others(candidateExam, scheduledExams)) {
            if (!hasRequiredBreak(candidateExam, other)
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
                // Overlaps are STUDENT_OVERLAP's job; report only "back-to-back" here.
                if (hasRequiredBreak(a, b) || ExamUtils.slotsOverlap(a, b)) {
                    continue;
                }
                Set<String> common = ExamUtils.commonStudents(a, b);
                for (String studentId : common) {
                    violations.add(new ConstraintViolation(getType(),
                            ExamUtils.courseCode(a), studentId, null,
                            a.getDay(), Math.max(ExamUtils.startSlot(a), ExamUtils.startSlot(b)),
                            "Student " + studentId + " has no free slot between "
                                    + ExamUtils.describe(a) + " and " + ExamUtils.describe(b) + "."));
                }
            }
        }
        return violations;
    }

    /**
     * True when the two exams are on different days, or there is at least one
     * empty slot between them: start2 > end1 + 1 OR start1 > end2 + 1.
     */
    public boolean hasRequiredBreak(Exam exam1, Exam exam2) {
        if (!ExamUtils.sameDay(exam1, exam2)) {
            return true;
        }
        return ExamUtils.startSlot(exam2) > ExamUtils.endSlot(exam1) + 1
                || ExamUtils.startSlot(exam1) > ExamUtils.endSlot(exam2) + 1;
    }
}

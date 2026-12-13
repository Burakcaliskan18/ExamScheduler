package com.examscheduler.constraint;

import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;

import java.util.ArrayList;
import java.util.List;

/**
 * SRS 2.2.1.2 / 2.2.1.3: an exam needs ceil(duration / slotDuration) consecutive
 * slots, and all of them must lie inside one day (1 &lt;= start, end &lt;= slotsPerDay).
 */
public class ExamDurationSlotConstraint implements Constraint {
    private final int slotDurationMinutes;
    private final int slotsPerDay;

    public ExamDurationSlotConstraint(int slotDurationMinutes, int slotsPerDay) {
        if (slotDurationMinutes <= 0) {
            throw new IllegalArgumentException("Slot duration must be positive: " + slotDurationMinutes);
        }
        if (slotsPerDay <= 0) {
            throw new IllegalArgumentException("Slots per day must be positive: " + slotsPerDay);
        }
        this.slotDurationMinutes = slotDurationMinutes;
        this.slotsPerDay = slotsPerDay;
    }

    /** Ceiling division, e.g. 90 min with 60-min slots needs 2 slots, 120 needs 2, 121 needs 3. */
    public int calculateRequiredSlots(int examDurationMinutes) {
        if (examDurationMinutes <= 0) {
            throw new IllegalArgumentException("Exam duration must be positive: " + examDurationMinutes);
        }
        return (examDurationMinutes + slotDurationMinutes - 1) / slotDurationMinutes;
    }

    /** True when slots startSlot .. startSlot+requiredSlots-1 all exist on a single day. */
    public boolean areSlotsConsecutiveAndWithinDay(int startSlot, int requiredSlots) {
        if (startSlot < 1 || requiredSlots < 1) {
            return false;
        }
        return startSlot + requiredSlots - 1 <= slotsPerDay;
    }

    @Override
    public ConstraintType getType() {
        return ConstraintType.EXAM_DURATION_SLOT;
    }

    @Override
    public boolean isSatisfied(Exam candidateExam, List<Exam> scheduledExams) {
        return problemWith(candidateExam) == null;
    }

    @Override
    public List<ConstraintViolation> validateAll(List<Exam> scheduledExams) {
        List<ConstraintViolation> violations = new ArrayList<>();
        if (scheduledExams == null) {
            return violations;
        }
        for (Exam exam : scheduledExams) {
            String problem = problemWith(exam);
            if (problem != null) {
                violations.add(new ConstraintViolation(getType(), ExamUtils.courseCode(exam), null, null,
                        exam.getDay(), exam.getStartSlot(), problem));
            }
        }
        return violations;
    }

    public int getSlotDurationMinutes() {
        return slotDurationMinutes;
    }

    public int getSlotsPerDay() {
        return slotsPerDay;
    }

    /** Returns a human readable reason, or null when the exam is fine. */
    private String problemWith(Exam exam) {
        if (exam == null) {
            return "Exam is missing.";
        }
        String code = ExamUtils.courseCode(exam);
        if (!ExamUtils.isPlaced(exam)) {
            return "Exam " + code + " has no day/start slot assigned.";
        }
        Course course = exam.getCourse();
        if (course != null && course.getExamDurationMinutes() > 0) {
            int expected = calculateRequiredSlots(course.getExamDurationMinutes());
            if (exam.getRequiredSlots() != expected) {
                return "Exam " + code + " occupies " + exam.getRequiredSlots() + " slot(s) but its "
                        + course.getExamDurationMinutes() + "-minute duration needs " + expected + ".";
            }
        }
        if (!areSlotsConsecutiveAndWithinDay(exam.getStartSlot(), exam.getRequiredSlots())) {
            return "Exam " + code + " (slots " + exam.getStartSlot() + "-" + ExamUtils.endSlot(exam)
                    + ") does not fit within the " + slotsPerDay + " slots of day " + exam.getDay() + ".";
        }
        return null;
    }
}

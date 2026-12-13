package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;

import java.util.ArrayList;
import java.util.List;

/**
 * SRS 2.2.1.7 - 2.2.1.9:
 *  - CLASSROOM_CAPACITY: total capacity of the assigned rooms covers every registered
 *    student, and no single room gets more students than it can hold.
 *  - CLASSROOM_CONFLICT: a room hosts at most one exam during each occupied slot
 *    (a multi-slot exam keeps its rooms reserved for all of its slots).
 *
 * In {@link #isSatisfied} an exam without classroom assignments yet is accepted, so the
 * scheduler can check time constraints first and allocate rooms afterwards. The full
 * {@link #validateAll} check does require rooms.
 */
public class ClassroomCapacityConstraint implements Constraint {

    @Override
    public ConstraintType getType() {
        return ConstraintType.CLASSROOM_CAPACITY;
    }

    @Override
    public boolean isSatisfied(Exam candidateExam, List<Exam> scheduledExams) {
        List<Classroom> rooms = ExamUtils.classrooms(candidateExam);
        if (rooms.isEmpty()) {
            return true; // rooms not allocated yet
        }
        if (!hasSufficientCapacity(studentCount(candidateExam), rooms)) {
            return false;
        }
        if (overfilledRoom(candidateExam) != null) {
            return false;
        }
        List<Exam> others = ExamUtils.others(candidateExam, scheduledExams);
        for (Classroom room : rooms) {
            if (!isClassroomAvailable(room, candidateExam.getDay(), ExamUtils.startSlot(candidateExam),
                    ExamUtils.endSlot(candidateExam), others)) {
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
        for (Exam exam : scheduledExams) {
            String code = ExamUtils.courseCode(exam);
            List<Classroom> rooms = ExamUtils.classrooms(exam);
            int students = studentCount(exam);
            if (rooms.isEmpty()) {
                violations.add(new ConstraintViolation(ConstraintType.CLASSROOM_CAPACITY, code, null, null,
                        exam.getDay(), exam.getStartSlot(), "Exam " + code + " has no classroom assigned."));
            } else if (!hasSufficientCapacity(students, rooms)) {
                violations.add(new ConstraintViolation(ConstraintType.CLASSROOM_CAPACITY, code, null, null,
                        exam.getDay(), exam.getStartSlot(),
                        "Exam " + code + " has " + students + " students but its classrooms hold only "
                                + totalCapacity(rooms) + "."));
            }
            ClassroomAssignment over = overfilledRoom(exam);
            if (over != null) {
                Classroom r = over.getClassroom();
                violations.add(new ConstraintViolation(ConstraintType.CLASSROOM_CAPACITY, code, null,
                        r.getClassroomId(), exam.getDay(), exam.getStartSlot(),
                        "Classroom " + r.getClassroomId() + " has " + sizeOf(over) + " students for exam "
                                + code + " but capacity " + r.getCapacity() + "."));
            }
        }
        // Double booking: same room, same day, overlapping slots.
        for (int i = 0; i < scheduledExams.size(); i++) {
            for (int j = i + 1; j < scheduledExams.size(); j++) {
                Exam a = scheduledExams.get(i);
                Exam b = scheduledExams.get(j);
                if (!ExamUtils.slotsOverlap(a, b)) {
                    continue;
                }
                for (Classroom ra : ExamUtils.classrooms(a)) {
                    for (Classroom rb : ExamUtils.classrooms(b)) {
                        if (sameRoom(ra, rb)) {
                            violations.add(new ConstraintViolation(ConstraintType.CLASSROOM_CONFLICT,
                                    ExamUtils.courseCode(a), null, ra.getClassroomId(), a.getDay(),
                                    Math.max(ExamUtils.startSlot(a), ExamUtils.startSlot(b)),
                                    "Classroom " + ra.getClassroomId() + " is double-booked by "
                                            + ExamUtils.describe(a) + " and " + ExamUtils.describe(b) + "."));
                        }
                    }
                }
            }
        }
        return violations;
    }

    public boolean hasSufficientCapacity(int studentCount, List<Classroom> assignedClassrooms) {
        return assignedClassrooms != null && totalCapacity(assignedClassrooms) >= studentCount;
    }

    /** True when no exam in the list uses this room on that day in any slot of [startSlot, endSlot]. */
    public boolean isClassroomAvailable(Classroom classroom, int day, int startSlot, int endSlot,
                                        List<Exam> scheduledExams) {
        if (classroom == null || scheduledExams == null) {
            return true;
        }
        for (Exam exam : scheduledExams) {
            if (!ExamUtils.isPlaced(exam) || exam.getDay() != day) {
                continue;
            }
            boolean overlaps = startSlot <= ExamUtils.endSlot(exam) && ExamUtils.startSlot(exam) <= endSlot;
            if (!overlaps) {
                continue;
            }
            for (Classroom used : ExamUtils.classrooms(exam)) {
                if (sameRoom(used, classroom)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int totalCapacity(List<Classroom> rooms) {
        int total = 0;
        for (Classroom r : rooms) {
            total += r.getCapacity();
        }
        return total;
    }

    private static int studentCount(Exam exam) {
        Course course = exam.getCourse();
        return course == null || course.getStudents() == null ? 0 : course.getStudents().size();
    }

    private static int sizeOf(ClassroomAssignment a) {
        return a.getStudents() == null ? 0 : a.getStudents().size();
    }

    /** First assignment that seats more students than its room holds, or null. */
    private static ClassroomAssignment overfilledRoom(Exam exam) {
        List<ClassroomAssignment> assignments = exam.getClassroomAssignments();
        if (assignments == null) {
            return null;
        }
        for (ClassroomAssignment a : assignments) {
            if (a != null && a.getClassroom() != null && sizeOf(a) > a.getClassroom().getCapacity()) {
                return a;
            }
        }
        return null;
    }

    private static boolean sameRoom(Classroom a, Classroom b) {
        return a.getClassroomId() != null && a.getClassroomId().equals(b.getClassroomId());
    }
}

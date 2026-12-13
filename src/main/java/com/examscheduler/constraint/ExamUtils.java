package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Package-private helpers shared by the constraints.
 *
 * The constraint package only depends on these model getters:
 * Exam.getCourse/getDay/getStartSlot/getRequiredSlots/getClassroomAssignments,
 * Course.getCourseCode/getExamDurationMinutes/getStudents, Student.getStudentId,
 * ClassroomAssignment.getClassroom/getStudents and Classroom.getClassroomId/getCapacity.
 * End slot is computed here as start + required - 1 (design doc 2.1.1),
 * so we do not depend on how Exam.getEndSlot() is implemented.
 */
final class ExamUtils {

    private ExamUtils() {
    }

    static int startSlot(Exam exam) {
        return exam.getStartSlot();
    }

    static int endSlot(Exam exam) {
        return exam.getStartSlot() + exam.getRequiredSlots() - 1;
    }

    /** An exam counts as placed when it has a day and a start slot (both 1-based). */
    static boolean isPlaced(Exam exam) {
        return exam != null && exam.getDay() >= 1 && exam.getStartSlot() >= 1;
    }

    static boolean sameDay(Exam a, Exam b) {
        return isPlaced(a) && isPlaced(b) && a.getDay() == b.getDay();
    }

    /** Closed intervals [startA, endA] and [startB, endB] share at least one slot on the same day. */
    static boolean slotsOverlap(Exam a, Exam b) {
        return sameDay(a, b) && startSlot(a) <= endSlot(b) && startSlot(b) <= endSlot(a);
    }

    static String courseCode(Exam exam) {
        Course course = exam.getCourse();
        return course == null ? "?" : course.getCourseCode();
    }

    static Set<String> studentIds(Exam exam) {
        Course course = exam.getCourse();
        if (course == null || course.getStudents() == null) {
            return Collections.emptySet();
        }
        Set<String> ids = new HashSet<>();
        for (Student s : course.getStudents()) {
            if (s != null && s.getStudentId() != null) {
                ids.add(s.getStudentId());
            }
        }
        return ids;
    }

    /** Student ids registered to both exams, in a stable order for readable messages. */
    static Set<String> commonStudents(Exam a, Exam b) {
        Set<String> idsA = studentIds(a);
        Set<String> common = new LinkedHashSet<>();
        for (String id : studentIds(b)) {
            if (idsA.contains(id)) {
                common.add(id);
            }
        }
        return common;
    }

    static List<Classroom> classrooms(Exam exam) {
        List<ClassroomAssignment> assignments = exam.getClassroomAssignments();
        if (assignments == null) {
            return Collections.emptyList();
        }
        List<Classroom> rooms = new ArrayList<>();
        for (ClassroomAssignment a : assignments) {
            if (a != null && a.getClassroom() != null) {
                rooms.add(a.getClassroom());
            }
        }
        return rooms;
    }

    /** Other exams in the list, skipping the candidate itself (compared by identity). */
    static List<Exam> others(Exam candidate, List<Exam> scheduled) {
        if (scheduled == null) {
            return Collections.emptyList();
        }
        List<Exam> result = new ArrayList<>(scheduled.size());
        for (Exam e : scheduled) {
            if (e != null && e != candidate) {
                result.add(e);
            }
        }
        return result;
    }

    static String describe(Exam exam) {
        return courseCode(exam) + " (day " + exam.getDay() + ", slots "
                + startSlot(exam) + "-" + endSlot(exam) + ")";
    }
}

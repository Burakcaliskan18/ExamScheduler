package com.examscheduler.query;

import com.examscheduler.model.Exam;
import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.Optional;

/**
 * Provides different views of a generated exam schedule
 * without modifying the scheduled exams.
 */
public class ScheduleQueryService {

    private final List<Exam> exams;

    /**
     * Creates a query service for the given exam list.
     *
     * @param exams the list of exams
     */
    public ScheduleQueryService(List<Exam> exams) {
        this.exams = exams;
    }

    /**
     * Returns the scheduled exams of a classroom
     * in chronological order.
     *
     * @param classroomId the classroom ID
     * @return the exams using the specified classroom
     */
    public List<Exam> getClassroomSchedule(String classroomId) {
        List<Exam> result = new ArrayList<>();

        // Find scheduled exams using the specified classroom.
        for (Exam exam : exams) {
            if (exam.isScheduled()
                    && exam.usesClassroom(classroomId)) {
                result.add(exam);
            }
        }

        // Sort exams by day and starting slot.
        result.sort(
                Comparator.comparingInt(Exam::getDay)
                        .thenComparingInt(Exam::getStartSlot));

        return result;
    }

    /**
     * Returns the scheduled exams of a student
     * in chronological order.
     *
     * @param studentId the student ID
     * @return the exams of the specified student
     */
    public List<Exam> getStudentSchedule(String studentId) {
        List<Exam> result = new ArrayList<>();

        // Find scheduled exams involving the specified student.
        for (Exam exam : exams) {
            if (exam.isScheduled()
                    && exam.hasStudent(studentId)) {
                result.add(exam);
            }
        }

        // Sort exams by day and starting slot.
        result.sort(
                Comparator.comparingInt(Exam::getDay)
                        .thenComparingInt(Exam::getStartSlot));

        return result;
    }

    /**
     * Finds the scheduled exam of a course.
     *
     * @param courseCode the course code
     * @return the scheduled exam, or an empty Optional
     */
    public Optional<Exam> getCourseSchedule(String courseCode) {
        if (courseCode == null) {
            return Optional.empty();
        }

        // Search for the scheduled exam of the course.
        for (Exam exam : exams) {
            if (exam.isScheduled()
                    && exam.getCourse().getCourseCode()
                    .equals(courseCode.trim())) {

                return Optional.of(exam);
            }
        }

        return Optional.empty();
    }

    /**
     * Returns the scheduled exams of a day grouped by slot.
     * Multi-slot exams appear in every slot they occupy.
     *
     * @param day the day number
     * @return a map of occupied slots and their exams
     */
    public Map<Integer, List<Exam>> getDaySchedule(int day) {
        Map<Integer, List<Exam>> result = new TreeMap<>();

        for (Exam exam : exams) {

            // Ignore unscheduled exams and exams on other days.
            if (!exam.isScheduled() || exam.getDay() != day) {
                continue;
            }

            // Include the exam in every slot it occupies.
            for (int slot = exam.getStartSlot();
                 slot <= exam.getEndSlot(); slot++) {

                result.computeIfAbsent(
                        slot, key -> new ArrayList<>()).add(exam);
            }
        }

        return result;
    }

    /**
     * Finds the classroom assigned to a student
     * for a particular course exam.
     *
     * @param studentId the student ID
     * @param courseCode the course code
     * @return the assigned classroom, or an empty Optional
     */
    public Optional<Classroom> getStudentClassroom(String studentId, String courseCode) {
        if (studentId == null) {
            return Optional.empty();
        }

        Optional<Exam> courseExam = getCourseSchedule(courseCode);

        // Return an empty result if the exam does not exist.
        if (courseExam.isEmpty()) {
            return Optional.empty();
        }

        // Search the classroom assignments for the student.
        for (ClassroomAssignment assignment :
                courseExam.get().getClassroomAssignments()) {

            if (assignment.containsStudent(studentId.trim())) {
                return Optional.of(assignment.getClassroom());
            }
        }

        return Optional.empty();    }
}
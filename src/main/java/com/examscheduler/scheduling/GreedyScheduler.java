
package com.examscheduler.scheduling;

import com.examscheduler.model.*;
import com.examscheduler.constraint.*;
import com.examscheduler.allocation.*;
import java.util.*;

public class GreedyScheduler implements SchedulingAlgorithm {

    @Override
    public SchedulingResult schedule(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config) {

        String problem = inputProblem(courses, classrooms, config);

        if (problem != null) {
            return failure(problem);
        }

        return runGreedy(
                sortCourses(courses),
                classrooms,
                config,
                0L,
                "Greedy"
        );
    }

    SchedulingResult scheduleInOrder(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config,
            long deadline) {

        String problem = inputProblem(courses, classrooms, config);

        if (problem != null) {
            return failure(problem);
        }

        return runGreedy(
                courses,
                classrooms,
                config,
                deadline,
                "Randomized Greedy"
        );
    }

    private SchedulingResult runGreedy(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config,
            long deadline,
            String algorithm) {

        if (shouldStop(deadline)) {
            return stoppedResult();
        }

        ScheduleState state = new ScheduleState();

        ScheduleValidator validator = new ScheduleValidator(
                config.getSlotDurationMinutes(),
                config.getSlotsPerDay());

        ExamDurationSlotConstraint duration =
                new ExamDurationSlotConstraint(
                        config.getSlotDurationMinutes(),
                        config.getSlotsPerDay());

        ClassroomAllocator rooms = new ClassroomAllocator(
                classrooms,
                new ClassroomOccupancy(
                        classrooms,
                        config.getNumberOfDays(),
                        config.getSlotsPerDay()));

        StudentAllocator students = new StudentAllocator();

        for (Course course : courses) {

            if (shouldStop(deadline)) {
                return stoppedResult();
            }

            Optional<Exam> placement = findFeasiblePlacement(
                    course,
                    state,
                    config,
                    validator,
                    duration,
                    rooms,
                    students,
                    deadline);

            if (shouldStop(deadline)) {
                return stoppedResult();
            }

            if (placement.isEmpty()) {
                return failure(algorithm + " could not place "
                        + course.getCourseCode() + ".");
            }

            placeExam(placement.get(), state, rooms);
        }

        if (shouldStop(deadline)) {
            return stoppedResult();
        }

        return finish(state, validator, algorithm);
    }

    static List<Course> sortCourses(List<Course> courses) {

        List<Course> sorted = new ArrayList<>(courses);
        Map<Course, Integer> conflictDegrees = new HashMap<>();

        for (Course course : courses) {
            conflictDegrees.put(course, 0);
        }

        for (int i = 0; i < courses.size(); i++) {

            Course first = courses.get(i);

            for (int j = i + 1; j < courses.size(); j++) {

                Course second = courses.get(j);

                if (haveCommonStudent(first, second)) {

                    conflictDegrees.put(first,
                            conflictDegrees.get(first) + 1);

                    conflictDegrees.put(second,
                            conflictDegrees.get(second) + 1);
                }
            }
        }

        sorted.sort(
                Comparator.comparingInt(
                                (Course course) -> conflictDegrees.get(course))
                        .reversed()
                        .thenComparing(
                                Comparator.comparingInt(
                                        Course::getStudentCount).reversed())
                        .thenComparing(
                                Comparator.comparingInt(
                                        Course::getExamDurationMinutes).reversed())
                        .thenComparing(Course::getCourseCode));

        return sorted;
    }

    private static boolean haveCommonStudent(
            Course first, Course second) {

        if (first.getStudentCount() > second.getStudentCount()) {
            Course temp = first;
            first = second;
            second = temp;
        }

        for (Student student : first.getStudents()) {

            if (second.hasStudent(student.getStudentId())) {
                return true;
            }
        }

        return false;
    }

    static List<TimeSlot> generateCandidateSlots(
            int requiredSlots,
            SchedulingConfig config) {

        List<TimeSlot> slots = new ArrayList<>();

        if (requiredSlots < 1 ||
                requiredSlots > config.getSlotsPerDay()) {
            return slots;
        }

        for (int day = 1;
             day <= config.getNumberOfDays();
             day++) {

            for (int start = 1;
                 start <= config.getSlotsPerDay() - requiredSlots + 1;
                 start++) {

                slots.add(new TimeSlot(
                        day,
                        start,
                        start + requiredSlots - 1));
            }
        }

        return slots;
    }

    private Optional<Exam> findFeasiblePlacement(
            Course course,
            ScheduleState state,
            SchedulingConfig config,
            ScheduleValidator validator,
            ExamDurationSlotConstraint durationConstraint,
            ClassroomAllocator classroomAllocator,
            StudentAllocator studentAllocator,
            long deadline) {

        int required = durationConstraint.calculateRequiredSlots(
                course.getExamDurationMinutes());

        List<Exam> existing = state.getScheduledExams();

        for (TimeSlot slot : generateCandidateSlots(required, config)) {

            if (shouldStop(deadline)) {
                return Optional.empty();
            }

            Exam exam = new Exam(course, required);

            exam.assignTime(
                    slot.getDay(),
                    slot.getStartSlot());

            if (!validator.canAssign(exam, existing)) {
                continue;
            }

            Optional<List<Classroom>> rooms =
                    classroomAllocator.allocateClassrooms(
                            course,
                            slot.getDay(),
                            slot.getStartSlot(),
                            slot.getEndSlot());

            if (rooms.isEmpty()) {
                continue;
            }

            exam.assignClassrooms(
                    studentAllocator.assignStudents(course, rooms.get()));

            if (validator.canAssign(exam, existing)) {
                return Optional.of(exam);
            }
        }

        return Optional.empty();
    }

    private boolean shouldStop(long deadline) {

        return Thread.currentThread().isInterrupted()
                || (deadline != 0L
                && System.nanoTime() - deadline >= 0);
    }

    private SchedulingResult stoppedResult() {

        if (Thread.currentThread().isInterrupted()) {
            return failure("Schedule generation was cancelled.");
        }

        return failure("Greedy retry timed out.");
    }

    static void placeExam(
            Exam exam,
            ScheduleState state,
            ClassroomAllocator classroomAllocator) {

        classroomAllocator.reserveClassrooms(
                assignedRooms(exam),
                exam.getDay(),
                exam.getStartSlot(),
                exam.getEndSlot());

        state.addExam(exam);
    }

    static List<Classroom> assignedRooms(Exam exam) {

        return exam.getClassroomAssignments()
                .stream()
                .map(ClassroomAssignment::getClassroom)
                .toList();
    }

    static SchedulingResult finish(
            ScheduleState state,
            ScheduleValidator validator,
            String algorithm) {

        List<Exam> exams = state.getScheduledExams();

        ValidationReport report = validator.validateSchedule(exams);

        if (!report.isValid()) {
            return failure(algorithm + ": " + report);
        }

        return new SchedulingResult(
                true,
                exams,
                "Schedule generated successfully using "
                        + algorithm + ".");
    }

    static SchedulingResult failure(String message) {

        return new SchedulingResult(
                false,
                List.of(),
                message);
    }

    static String inputProblem(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config) {

        if (courses == null ||
                classrooms == null ||
                config == null) {

            return "Scheduling inputs must not be null.";
        }

        Set<String> codes = new HashSet<>();

        for (Course course : courses) {

            if (course == null) {
                return "Course list must not contain null.";
            }

            if (course.getStudentCount() == 0) {
                return "Course " + course.getCourseCode()
                        + " has no registered students.";
            }

            if (!course.isValid()) {
                return "Invalid course: " + course.getCourseCode()
                        + ". A valid code and positive exam duration "
                        + "are required.";
            }

            if (!codes.add(course.getCourseCode())) {
                return "Duplicate course: " + course.getCourseCode();
            }
        }

        Set<String> ids = new HashSet<>();

        for (Classroom room : classrooms) {

            if (room == null) {
                return "Classrooms must not contain null.";
            }

            if (!ids.add(room.getClassroomId())) {
                return "Duplicate classroom: " + room.getClassroomId();
            }
        }

        if (!courses.isEmpty() && classrooms.isEmpty()) {
            return "No classrooms available.";
        }

        return null;
    }
}

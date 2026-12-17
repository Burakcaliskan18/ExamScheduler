
package com.examscheduler.scheduling;

import com.examscheduler.model.*;
import com.examscheduler.constraint.*;
import com.examscheduler.allocation.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class BacktrackingScheduler implements SchedulingAlgorithm {

    @Override
    public SchedulingResult schedule(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config) {

        if (Thread.currentThread().isInterrupted()) {
            return cancelledResult();
        }

        String problem = GreedyScheduler.inputProblem(
                courses, classrooms, config);

        if (problem != null) {
            return GreedyScheduler.failure(problem);
        }

        FeasibilityReport feasibility = new FeasibilityChecker(
                config.getNumberOfDays(),
                config.getSlotsPerDay(),
                config.getSlotDurationMinutes())
                .check(courses, classrooms);

        if (Thread.currentThread().isInterrupted()) {
            return cancelledResult();
        }

        if (!feasibility.isFeasible()) {
            return GreedyScheduler.failure(feasibility.getSummary());
        }

        long deadline = System.nanoTime()
                + TimeUnit.MILLISECONDS.toNanos(
                config.getTimeoutMillis());

        return searchWithDeadline(
                courses, classrooms, config, deadline);
    }

    SchedulingResult searchWithDeadline(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config,
            long deadline) {

        if (Thread.currentThread().isInterrupted()) {
            return cancelledResult();
        }

        if (isTimedOut(deadline)) {
            return timeoutResult(config);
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

        boolean success = backtrack(
                0,
                GreedyScheduler.sortCourses(courses),
                state,
                config,
                validator,
                duration,
                rooms,
                students,
                deadline);

        if (Thread.currentThread().isInterrupted()) {
            return cancelledResult();
        }

        if (success) {
            return GreedyScheduler.finish(
                    state, validator, "Backtracking");
        }

        if (isTimedOut(deadline)) {
            return timeoutResult(config);
        }

        return GreedyScheduler.failure(
                "No valid schedule found. Try increasing "
                        + "exam days or slots, or adding classrooms.");
    }

    private boolean backtrack(
            int courseIndex,
            List<Course> courses,
            ScheduleState state,
            SchedulingConfig config,
            ScheduleValidator validator,
            ExamDurationSlotConstraint durationConstraint,
            ClassroomAllocator classroomAllocator,
            StudentAllocator studentAllocator,
            long deadline) {

        if (shouldStop(deadline)) {
            return false;
        }

        if (courseIndex == courses.size()) {
            return true;
        }

        Course course = courses.get(courseIndex);

        int required = durationConstraint.calculateRequiredSlots(
                course.getExamDurationMinutes());

        List<Exam> existing = state.getScheduledExams();

        for (TimeSlot slot :
                GreedyScheduler.generateCandidateSlots(required, config)) {

            if (shouldStop(deadline)) {
                return false;
            }

            Exam exam = new Exam(course, required);

            exam.assignTime(
                    slot.getDay(),
                    slot.getStartSlot());

            if (!validator.canAssign(exam, existing)) {
                continue;
            }

            Iterable<List<Classroom>> combinations =
                    classroomAllocator.findFeasibleCombinations(
                            course,
                            slot.getDay(),
                            slot.getStartSlot(),
                            slot.getEndSlot(),
                            deadline);

            if (shouldStop(deadline)) {
                return false;
            }

            for (List<Classroom> rooms : combinations) {

                if (shouldStop(deadline)) {
                    return false;
                }

                exam.assignClassrooms(
                        studentAllocator.assignStudents(course, rooms));

                if (!validator.canAssign(exam, existing)) {
                    continue;
                }

                GreedyScheduler.placeExam(
                        exam, state, classroomAllocator);

                if (backtrack(
                        courseIndex + 1,
                        courses,
                        state,
                        config,
                        validator,
                        durationConstraint,
                        classroomAllocator,
                        studentAllocator,
                        deadline)) {

                    return true;
                }

                undoPlacement(exam, state, classroomAllocator);

                if (shouldStop(deadline)) {
                    return false;
                }
            }
        }

        return false;
    }

    private boolean isTimedOut(long deadline) {
        return System.nanoTime() - deadline >= 0;
    }

    private boolean shouldStop(long deadline) {

        return Thread.currentThread().isInterrupted()
                || isTimedOut(deadline);
    }

    private SchedulingResult timeoutResult(
            SchedulingConfig config) {

        return GreedyScheduler.failure(
                "No valid schedule found within "
                        + config.getTimeoutMillis()
                        + " milliseconds. Search timed out. "
                        + "Try increasing exam days, slots, "
                        + "classrooms or the timeout limit.");
    }

    private SchedulingResult cancelledResult() {

        return GreedyScheduler.failure(
                "Schedule generation was cancelled.");
    }

    private void undoPlacement(
            Exam exam,
            ScheduleState state,
            ClassroomAllocator classroomAllocator) {

        classroomAllocator.releaseClassrooms(
                GreedyScheduler.assignedRooms(exam),
                exam.getDay(),
                exam.getStartSlot(),
                exam.getEndSlot());

        state.removeExam(exam);
    }
}

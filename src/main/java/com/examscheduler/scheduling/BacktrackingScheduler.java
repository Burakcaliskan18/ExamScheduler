
package com.examscheduler.scheduling;

import com.examscheduler.model.*;
import com.examscheduler.constraint.*;
import com.examscheduler.allocation.*;
import java.util.List;

public class BacktrackingScheduler implements SchedulingAlgorithm {

    @Override
    public SchedulingResult schedule(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config) {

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

        if (!feasibility.isFeasible()) {
            return GreedyScheduler.failure(feasibility.getSummary());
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

        if (backtrack(
                0,
                GreedyScheduler.sortCourses(courses),
                state,
                config,
                validator,
                duration,
                rooms,
                students)) {

            return GreedyScheduler.finish(
                    state, validator, "Backtracking");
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
            StudentAllocator studentAllocator) {

        if (courseIndex == courses.size()) {
            return true;
        }

        Course course = courses.get(courseIndex);

        int required = durationConstraint.calculateRequiredSlots(
                course.getExamDurationMinutes());

        List<Exam> existing = state.getScheduledExams();

        for (TimeSlot slot :
                GreedyScheduler.generateCandidateSlots(required, config)) {

            Exam exam = new Exam(course, required);

            exam.assignTime(
                    slot.getDay(),
                    slot.getStartSlot());

            if (!validator.canAssign(exam, existing)) {
                continue;
            }

            List<List<Classroom>> combinations =
                    classroomAllocator.findFeasibleCombinations(
                            course,
                            slot.getDay(),
                            slot.getStartSlot(),
                            slot.getEndSlot());

            for (List<Classroom> rooms : combinations) {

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
                        studentAllocator)) {

                    return true;
                }

                undoPlacement(exam, state, classroomAllocator);
            }
        }

        return false;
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

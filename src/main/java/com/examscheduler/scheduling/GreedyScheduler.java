package com.examscheduler.scheduling;

import com.examscheduler.model.Course;
import com.examscheduler.model.Classroom;
import com.examscheduler.model.Exam;
import com.examscheduler.constraint.ScheduleValidator;
import com.examscheduler.constraint.ExamDurationSlotConstraint;
import com.examscheduler.allocation.ClassroomAllocator;
import com.examscheduler.allocation.StudentAllocator;

import java.util.List;
import java.util.Optional;

public class GreedyScheduler implements SchedulingAlgorithm {

    @Override
    public SchedulingResult schedule(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config) {
        throw new UnsupportedOperationException();
    }

    private List<Course> sortCourses(List<Course> courses) {
        throw new UnsupportedOperationException();
    }

    private List<TimeSlot> generateCandidateSlots(
            int requiredSlots,
            SchedulingConfig config) {
        throw new UnsupportedOperationException();
    }

    private Optional<Exam> findFeasiblePlacement(
            Course course,
            ScheduleState state,
            SchedulingConfig config,
            ScheduleValidator validator,
            ExamDurationSlotConstraint durationConstraint,
            ClassroomAllocator classroomAllocator,
            StudentAllocator studentAllocator) {
        throw new UnsupportedOperationException();
    }

    private void placeExam(
            Exam exam,
            ScheduleState state,
            ClassroomAllocator classroomAllocator) {
        throw new UnsupportedOperationException();
    }
}

package com.examscheduler.scheduling;

import com.examscheduler.model.Course;
import com.examscheduler.model.Classroom;

import java.util.List;

public class ExamScheduler {

    private final SchedulingAlgorithm greedyScheduler;
    private final SchedulingAlgorithm backtrackingScheduler;

    public ExamScheduler() {
        this.greedyScheduler = new GreedyScheduler();
        this.backtrackingScheduler = new BacktrackingScheduler();
    }

    public SchedulingResult generateSchedule(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config) {
        throw new UnsupportedOperationException();
    }
}

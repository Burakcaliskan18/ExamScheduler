
package com.examscheduler.scheduling;

import com.examscheduler.model.Course;
import com.examscheduler.model.Classroom;
import com.examscheduler.constraint.FeasibilityChecker;
import com.examscheduler.constraint.FeasibilityReport;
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

        SchedulingResult result = greedyScheduler.schedule(
                courses, classrooms, config);

        if (result.isSuccess()) {
            return result;
        }

        return backtrackingScheduler.schedule(
                courses, classrooms, config);
    }
}

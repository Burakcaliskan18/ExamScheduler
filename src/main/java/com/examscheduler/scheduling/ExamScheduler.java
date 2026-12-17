
package com.examscheduler.scheduling;

import com.examscheduler.model.Course;
import com.examscheduler.model.Classroom;
import com.examscheduler.constraint.FeasibilityChecker;
import com.examscheduler.constraint.FeasibilityReport;

import java.util.*;
import java.util.concurrent.TimeUnit;

public class ExamScheduler {

    private static final long DEFAULT_RETRY_MILLIS = 1000L;
    private static final int MAX_RETRY_ATTEMPTS = 32;
    private static final long RANDOM_SEED = 42L;

    private final GreedyScheduler greedyScheduler;
    private final BacktrackingScheduler backtrackingScheduler;

    private final long retryBudgetMillis;

    public ExamScheduler() {

        this(DEFAULT_RETRY_MILLIS);
    }

    public ExamScheduler(long retryBudgetMillis) {

        if (retryBudgetMillis < 0 ||
                retryBudgetMillis > Long.MAX_VALUE / 1_000_000L) {

            throw new IllegalArgumentException(
                    "Invalid randomized retry duration.");
        }

        this.greedyScheduler = new GreedyScheduler();
        this.backtrackingScheduler = new BacktrackingScheduler();
        this.retryBudgetMillis = retryBudgetMillis;
    }

    public SchedulingResult generateSchedule(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config) {

        if (Thread.currentThread().isInterrupted()) {
            return cancelledResult();
        }

        if (courses == null || classrooms == null || config == null) {
            return GreedyScheduler.failure(
                    "Scheduling inputs must not be null.");
        }

        List<Course> activeCourses = new ArrayList<>();
        List<String> skippedCourses = new ArrayList<>();

        Set<String> courseCodes = new HashSet<>();

        for (Course course : courses) {

            if (course == null) {
                return GreedyScheduler.failure(
                        "Course list must not contain null.");
            }

            if (!courseCodes.add(course.getCourseCode())) {
                return GreedyScheduler.failure(
                        "Duplicate course: " + course.getCourseCode());
            }

            if (course.getStudentCount() == 0) {
                skippedCourses.add(course.getCourseCode());
            } else {
                activeCourses.add(course);
            }
        }

        if (activeCourses.isEmpty()) {
            return GreedyScheduler.failure(
                    "No courses with registered students are available."
                            + skippedWarning(skippedCourses));
        }

        String problem = GreedyScheduler.inputProblem(
                activeCourses, classrooms, config);

        if (problem != null) {
            return GreedyScheduler.failure(
                    problem + skippedWarning(skippedCourses));
        }

        FeasibilityReport feasibility = new FeasibilityChecker(
                config.getNumberOfDays(),
                config.getSlotsPerDay(),
                config.getSlotDurationMinutes())
                .check(activeCourses, classrooms);

        if (Thread.currentThread().isInterrupted()) {
            return cancelledResult();
        }

        if (!feasibility.isFeasible()) {
            return GreedyScheduler.failure(
                    feasibility.getSummary()
                            + skippedWarning(skippedCourses));
        }

        SchedulingResult result = greedyScheduler.schedule(
                activeCourses, classrooms, config);

        if (Thread.currentThread().isInterrupted()) {
            return cancelledResult();
        }

        if (!result.isSuccess() && retryBudgetMillis > 0) {

            result = tryRandomizedGreedy(
                    activeCourses,
                    classrooms,
                    config,
                    result);
        }

        if (Thread.currentThread().isInterrupted()) {
            return cancelledResult();
        }

        if (!result.isSuccess()) {

            long deadline = System.nanoTime()
                    + TimeUnit.MILLISECONDS.toNanos(
                    config.getTimeoutMillis());

            result = backtrackingScheduler.searchWithDeadline(
                    activeCourses,
                    classrooms,
                    config,
                    deadline);
        }

        if (skippedCourses.isEmpty()) {
            return result;
        }

        return new SchedulingResult(
                result.isSuccess(),
                result.getScheduledExams(),
                result.getMessage()
                        + skippedWarning(skippedCourses));
    }

    private SchedulingResult tryRandomizedGreedy(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config,
            SchedulingResult initialResult) {

        long deadline = System.nanoTime()
                + TimeUnit.MILLISECONDS.toNanos(retryBudgetMillis);

        Random random = new Random(RANDOM_SEED);

        for (int attempt = 0;
             attempt < MAX_RETRY_ATTEMPTS;
             attempt++) {

            if (Thread.currentThread().isInterrupted()
                    || System.nanoTime() - deadline >= 0) {

                break;
            }

            List<Course> shuffledCourses =
                    new ArrayList<>(courses);

            Collections.shuffle(shuffledCourses, random);

            SchedulingResult result =
                    greedyScheduler.scheduleInOrder(
                            shuffledCourses,
                            classrooms,
                            config,
                            deadline);

            if (result.isSuccess()) {
                return result;
            }
        }

        return initialResult;
    }

    private SchedulingResult cancelledResult() {

        return GreedyScheduler.failure(
                "Schedule generation was cancelled.");
    }

    private String skippedWarning(List<String> skippedCourses) {

        if (skippedCourses.isEmpty()) {
            return "";
        }

        return "\nWarning: Courses without registered students "
                + "were skipped: "
                + String.join(", ", skippedCourses) + ".";
    }
}

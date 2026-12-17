package com.examscheduler.scheduling;

import com.examscheduler.constraint.*;
import com.examscheduler.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static com.examscheduler.scheduling.SchedulingTestSupport.*;

@Timeout(value = 35, unit = TimeUnit.SECONDS)
class ExamSchedulerTest {

    @Test
    void examSchedulerFallsBackToBacktrackingWhenGreedyFails() {
        List<Course> courses = greedyTrap();

        assertTrue(new FeasibilityChecker(2, 4, 60)
                .check(courses, TRAP_ROOM).isFeasible());

        assertFalse(new GreedyScheduler()
                .schedule(courses, TRAP_ROOM, TRAP_CONFIG).isSuccess());

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(courses, TRAP_ROOM, TRAP_CONFIG);

        assertTrue(result.isSuccess(), result.getMessage());

        assertTrue(result.getMessage().contains("Backtracking"),
                result.getMessage());

        assertValidAndComplete(result, courses, TRAP_CONFIG);
    }

    @Test
    void examSchedulerUsesGreedyWhenItIsEnough() {
        List<Course> courses = List.of(
                course("A", 60, "s1"),
                course("B", 60, "s2"));

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(
                        courses,
                        List.of(room("R1", 5)),
                        new SchedulingConfig(1, 2, 60));

        assertTrue(result.isSuccess(), result.getMessage());

        assertTrue(result.getMessage().contains("Greedy"),
                result.getMessage());
    }

    @Test
    void obviouslyImpossibleInputIsRejectedByTheFeasibilityCheck() {

        List<Course> courses = List.of(
                course("A", 60, "s1"),
                course("B", 60, "s1"),
                course("C", 60, "s1"));

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(
                        courses,
                        List.of(room("R1", 5)),
                        new SchedulingConfig(1, 6, 60));

        assertFalse(result.isSuccess());

        assertTrue(result.getMessage().contains("at least 2"),
                result.getMessage());
    }

    @Test
    void invalidInputsAreRejected() {
        SchedulingConfig config = new SchedulingConfig(1, 4, 60);

        Course a = course("A", 60, "s1");

        assertFalse(new ExamScheduler().generateSchedule(
                List.of(a), List.of(), config).isSuccess());

        assertFalse(new ExamScheduler().generateSchedule(
                List.of(a, course("A", 60, "s2")),
                List.of(room("R1", 5)), config).isSuccess());

        assertFalse(new ExamScheduler().generateSchedule(
                List.of(new Course("EMPTY", 60)),
                List.of(room("R1", 5)), config).isSuccess());
    }
}

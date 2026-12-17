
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

        SchedulingResult result = new ExamScheduler(0)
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

        SchedulingConfig config =
                new SchedulingConfig(1, 4, 60);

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

    @Test
    void coursesWithoutStudentsAreSkipped() {

        Course first = course("CS101", 60, "S1", "S2");
        Course empty = new Course("CS102", 60);
        Course third = course("CS103", 60, "S3");

        List<Course> courses = List.of(first, empty, third);

        SchedulingConfig config =
                new SchedulingConfig(2, 3, 60);

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(
                        courses,
                        List.of(room("R1", 10)),
                        config);

        assertTrue(result.isSuccess(), result.getMessage());

        assertEquals(2, result.getScheduledExams().size());

        assertFalse(result.getScheduledExams().stream()
                .anyMatch(exam -> exam.getCourse()
                        .getCourseCode().equals("CS102")));

        assertTrue(result.getMessage().contains("CS102"));

        assertValidAndComplete(
                result,
                List.of(first, third),
                config);
    }

    @Test
    void allCoursesWithoutStudentsAreRejected() {

        List<Course> courses = List.of(
                new Course("CS101", 60),
                new Course("CS102", 60));

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(
                        courses,
                        List.of(room("R1", 10)),
                        new SchedulingConfig(2, 3, 60));

        assertFalse(result.isSuccess());

        assertTrue(result.getScheduledExams().isEmpty());

        assertTrue(result.getMessage().contains("CS101"));

        assertTrue(result.getMessage().contains("CS102"));
    }

    @Test
    void skippedCourseWarningIsPreservedDuringBacktracking() {

        List<Course> activeCourses = greedyTrap();

        List<Course> courses = new ArrayList<>(activeCourses);

        courses.add(new Course("EMPTY", 60));

        SchedulingResult result = new ExamScheduler(0)
                .generateSchedule(
                        courses,
                        TRAP_ROOM,
                        TRAP_CONFIG);

        assertTrue(result.isSuccess(), result.getMessage());

        assertTrue(result.getMessage().contains("Backtracking"));

        assertTrue(result.getMessage().contains("EMPTY"));

        assertValidAndComplete(
                result, activeCourses, TRAP_CONFIG);
    }

    @Test
    void interruptedThreadCancelsScheduleGeneration() {

        try {

            Thread.currentThread().interrupt();

            SchedulingResult result = new ExamScheduler()
                    .generateSchedule(
                            greedyTrap(),
                            TRAP_ROOM,
                            TRAP_CONFIG);

            assertFalse(result.isSuccess());

            assertTrue(result.getScheduledExams().isEmpty());

            assertTrue(result.getMessage().contains("cancelled"));

            assertTrue(Thread.currentThread().isInterrupted());

        } finally {

            Thread.interrupted();
        }
    }

    @Test
    void randomizedRetrySolvesGreedyTrapBeforeBacktracking() {

        List<Course> courses = greedyTrap();

        assertFalse(new GreedyScheduler().schedule(
                courses,
                TRAP_ROOM,
                TRAP_CONFIG).isSuccess());

        SchedulingResult result = new ExamScheduler(1000)
                .generateSchedule(
                        courses,
                        TRAP_ROOM,
                        TRAP_CONFIG);

        assertTrue(result.isSuccess(), result.getMessage());

        assertTrue(
                result.getMessage().contains("Randomized Greedy"),
                result.getMessage());

        assertValidAndComplete(
                result, courses, TRAP_CONFIG);
    }

    @Test
    void invalidRetryDurationIsRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ExamScheduler(-1));

        assertThrows(
                IllegalArgumentException.class,
                () -> new ExamScheduler(Long.MAX_VALUE));
    }
}

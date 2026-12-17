
package com.examscheduler.scheduling;

import com.examscheduler.constraint.*;
import com.examscheduler.allocation.*;
import com.examscheduler.model.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static com.examscheduler.scheduling.SchedulingTestSupport.*;

@Timeout(value = 35, unit = TimeUnit.SECONDS)
class BacktrackingSchedulerTest {

    @Test
    void backtrackingSolvesATightInput() {

        List<Course> courses = tightOneRoom();

        SchedulingConfig config =
                new SchedulingConfig(2, 3, 60);

        SchedulingResult result = new BacktrackingScheduler()
                .schedule(courses, List.of(room("R1", 1)), config);

        assertTrue(result.isSuccess(), result.getMessage());

        assertValidAndComplete(result, courses, config);
    }

    @Test
    void backtrackingReleasesRoomsWhenItUndoesAPlacement() {

        List<Course> courses = greedyTrap();

        assertFalse(new GreedyScheduler()
                .schedule(courses, TRAP_ROOM, TRAP_CONFIG).isSuccess());

        SchedulingResult result = new BacktrackingScheduler()
                .schedule(courses, TRAP_ROOM, TRAP_CONFIG);

        assertTrue(result.isSuccess(), result.getMessage());

        assertValidAndComplete(result, courses, TRAP_CONFIG);

        int used = 0;

        for (int day = 1; day <= 2; day++) {

            for (int slot = 1; slot <= 4; slot++) {

                int exams = examsUsing(
                        "R1", day, slot, result.getScheduledExams());

                assertTrue(exams <= 1);

                used += exams;
            }
        }

        assertEquals(7, used);
    }

    @Test
    void expiredDeadlineStopsTheRecursiveSearch() throws Exception {

        assertFalse(invokeEmptySearch(
                System.nanoTime() - TimeUnit.SECONDS.toNanos(1)));
    }

    @Test
    void validDeadlineAllowsTheBaseCase() throws Exception {

        assertTrue(invokeEmptySearch(
                System.nanoTime() + TimeUnit.SECONDS.toNanos(25)));
    }

    @Test
    void expiredDeadlineReturnsTimeoutMessage() {

        List<Course> courses = hiddenImpossible();

        List<Classroom> rooms = List.of(room("R1", 3));

        SchedulingConfig config =
                new SchedulingConfig(2, 3, 60, 100);

        assertTrue(new FeasibilityChecker(2, 3, 60)
                .check(courses, rooms).isFeasible());

        SchedulingResult result = assertTimeout(
                Duration.ofSeconds(2),
                () -> new BacktrackingScheduler()
                        .searchWithDeadline(
                                courses,
                                rooms,
                                config,
                                System.nanoTime() - 1));

        assertFalse(result.isSuccess());

        assertTrue(result.getScheduledExams().isEmpty());

        assertTrue(result.getMessage().contains("timed out"));

        assertTrue(result.getMessage().contains("100 milliseconds"));
    }

    @Test
    void impossibleInputReturnsWithinShortTimeLimit() {

        SchedulingConfig config =
                new SchedulingConfig(2, 3, 60, 1);

        SchedulingResult result = assertTimeout(
                Duration.ofSeconds(2),
                () -> new BacktrackingScheduler().schedule(
                        hiddenImpossible(),
                        List.of(room("R1", 3)),
                        config));

        assertFalse(result.isSuccess());

        assertTrue(result.getScheduledExams().isEmpty());

        assertTrue(result.getMessage().contains("No valid schedule"));
    }

    @Test
    void interruptedThreadCancelsBacktracking() {

        try {

            Thread.currentThread().interrupt();

            SchedulingResult result =
                    new BacktrackingScheduler().schedule(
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

    private boolean invokeEmptySearch(long deadline) throws Exception {

        SchedulingConfig config =
                new SchedulingConfig(1, 1, 60);

        ScheduleState state = new ScheduleState();

        ScheduleValidator validator =
                new ScheduleValidator(60, 1);

        ExamDurationSlotConstraint duration =
                new ExamDurationSlotConstraint(60, 1);

        List<Classroom> rooms = List.of(room("R1", 1));

        ClassroomAllocator allocator = new ClassroomAllocator(
                rooms, new ClassroomOccupancy(rooms, 1, 1));

        StudentAllocator students = new StudentAllocator();

        java.lang.reflect.Method method =
                BacktrackingScheduler.class.getDeclaredMethod(
                        "backtrack",
                        int.class,
                        List.class,
                        ScheduleState.class,
                        SchedulingConfig.class,
                        ScheduleValidator.class,
                        ExamDurationSlotConstraint.class,
                        ClassroomAllocator.class,
                        StudentAllocator.class,
                        long.class);

        method.setAccessible(true);

        boolean result = (boolean) method.invoke(
                new BacktrackingScheduler(),
                0,
                List.of(),
                state,
                config,
                validator,
                duration,
                allocator,
                students,
                deadline);

        assertTrue(state.getScheduledExams().isEmpty());

        return result;
    }
}

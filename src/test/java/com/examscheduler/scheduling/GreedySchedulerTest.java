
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
class GreedySchedulerTest {

    @Test
    void conflictDegreeTakesPriorityOverStudentCount() {

        Course a = course("A", 60, "x", "y");
        Course b = course("B", 60, "x");
        Course c = course("C", 60, "y");
        Course d = course("D", 120, "d1", "d2", "d3", "d4");

        List<Course> input = List.of(d, c, b, a);

        assertEquals(List.of(a, b, c, d),
                GreedyScheduler.sortCourses(input));

        assertEquals(List.of(d, c, b, a), input);
    }

    @Test
    void sharedStudentsCountAsOneCourseConflict() {

        Course a = course("A", 60, "x", "y", "z");
        Course b = course("B", 60, "x", "y", "z");
        Course c = course("C", 60, "p", "q");
        Course d = course("D", 60, "p");
        Course e = course("E", 60, "q");

        assertEquals(c,
                GreedyScheduler.sortCourses(
                        List.of(a, b, c, d, e)).get(0));
    }

    @Test
    void tieBreakersUseStudentCountDurationThenCode() {

        Course a = course("A", 60, "a");
        Course b = course("B", 60, "b");
        Course c = course("C", 120, "c");
        Course d = course("D", 60, "d1", "d2");

        assertEquals(List.of(d, c, a, b),
                GreedyScheduler.sortCourses(List.of(b, a, c, d)));
    }

    @Test
    void candidateSlotsRespectExamDurationAndDayBoundaries() {

        List<TimeSlot> slots = GreedyScheduler.generateCandidateSlots(
                2, new SchedulingConfig(2, 3, 60));

        assertEquals(4, slots.size());

        assertEquals(
                List.of("1:1:2", "1:2:3", "2:1:2", "2:2:3"),
                slots.stream().map(s ->
                        s.getDay() + ":" + s.getStartSlot()
                                + ":" + s.getEndSlot()).toList());
    }

    @Test
    void invalidSlotLengthsHaveNoCandidates() {

        SchedulingConfig config =
                new SchedulingConfig(1, 3, 60);

        assertTrue(GreedyScheduler.generateCandidateSlots(
                0, config).isEmpty());

        assertTrue(GreedyScheduler.generateCandidateSlots(
                4, config).isEmpty());
    }

    @Test
    void invalidInputIsRejectedBeforeScheduling() {

        SchedulingConfig config =
                new SchedulingConfig(1, 3, 60);

        assertFalse(new GreedyScheduler().schedule(
                null,
                List.of(room("R1", 5)),
                config).isSuccess());

        assertFalse(new GreedyScheduler().schedule(
                List.of(course("A", 60, "s1")),
                List.of(room("R1", 5), room("R1", 5)),
                config).isSuccess());
    }

    @Test
    void errorMessageIdentifiesCourseWithoutStudents() {

        List<Course> courses = List.of(
                course("CS101", 60, "S1"),
                new Course("CS102", 60));

        SchedulingResult result =
                new GreedyScheduler().schedule(
                        courses,
                        List.of(room("R1", 10)),
                        new SchedulingConfig(2, 3, 60));

        assertFalse(result.isSuccess());

        assertTrue(result.getMessage().contains("CS102"));

        assertTrue(result.getMessage()
                .contains("no registered students"));
    }
}

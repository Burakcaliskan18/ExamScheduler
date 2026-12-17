package com.examscheduler.scheduling;

import com.examscheduler.constraint.FeasibilityChecker;
import com.examscheduler.constraint.ScheduleValidator;
import com.examscheduler.constraint.ValidationReport;
import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for GreedyScheduler, BacktrackingScheduler and ExamScheduler (SRS 2.1.1.5, 2.2.1.3, 2.2.1.10).
 * All inputs use 60-minute slots; a 120-minute exam takes 2 slots.
 */
@Timeout(value = 10, unit = TimeUnit.SECONDS)
public class SchedulingAlgorithmTest {

    // ---------- Greedy ----------

    @Test
    void greedySchedulesAnEasyInput() {
        List<Course> courses = List.of(
                course("MATH", 60, "s1", "s2"),
                course("PHYS", 120, "s1", "s3"),
                course("CHEM", 60, "s2", "s3"));
        List<Classroom> rooms = List.of(room("R1", 5));
        SchedulingConfig config = new SchedulingConfig(2, 4, 60);

        SchedulingResult result = new GreedyScheduler().schedule(courses, rooms, config);

        assertTrue(result.isSuccess(), result.getMessage());
        assertValidAndComplete(result, courses, config);
    }

    @Test
    void largeExamIsSplitAcrossClassrooms() {
        Course big = course("BIG", 60, "s1", "s2", "s3", "s4", "s5");
        SchedulingConfig config = new SchedulingConfig(1, 1, 60);

        SchedulingResult result = new GreedyScheduler()
                .schedule(List.of(big), List.of(room("R1", 3), room("R2", 3)), config);

        assertTrue(result.isSuccess(), result.getMessage());
        assertValidAndComplete(result, List.of(big), config);
        assertEquals(2, result.getScheduledExams().get(0).getClassroomAssignments().size());
    }

    // ---------- Greedy fails, backtracking succeeds ----------

    /**
     * 2 days x 3 slots, one 1-seat room: all 6 room-slots must be used.
     * s1 takes CB (2 slots) + CD + CE, so CD and CE must share a day at slots 1 and 3.
     * Greedy puts CC (s3) into the first free slot of day 2 (slot 1), which leaves
     * CD and CE no valid pair of slots. Backtracking has to move CC to slot 2.
     */
    private static List<Course> greedyTrap() {
        return List.of(
                course("CA", 60, "s3"),
                course("CB", 120, "s1"),
                course("CC", 60, "s3"),
                course("CD", 60, "s1"),
                course("CE", 60, "s1"));
    }

    private static final List<Classroom> ONE_SEAT = List.of(room("R1", 1));
    private static final SchedulingConfig TRAP_CONFIG = new SchedulingConfig(2, 3, 60);

    @Test
    void greedyFailsOnTheTrap() {
        assertTrue(new FeasibilityChecker(2, 3, 60).check(greedyTrap(), ONE_SEAT).isFeasible());
        assertFalse(new GreedyScheduler().schedule(greedyTrap(), ONE_SEAT, TRAP_CONFIG).isSuccess());
    }

    @Test
    void backtrackingSolvesWhatGreedyCannot() {
        SchedulingResult result = new BacktrackingScheduler().schedule(greedyTrap(), ONE_SEAT, TRAP_CONFIG);

        assertTrue(result.isSuccess(), result.getMessage());
        assertValidAndComplete(result, greedyTrap(), TRAP_CONFIG);
    }

    @Test
    void backtrackingReleasesRoomsWhenItUndoesAPlacement() {
        // The solution needs every one of the 6 room-slots, including day 2 / slot 1,
        // which backtracking first gave to CC and had to take back. If undoPlacement
        // did not release the room, no complete schedule could be found.
        SchedulingResult result = new BacktrackingScheduler().schedule(greedyTrap(), ONE_SEAT, TRAP_CONFIG);

        assertTrue(result.isSuccess(), result.getMessage());
        for (int day = 1; day <= 2; day++) {
            for (int slot = 1; slot <= 3; slot++) {
                assertEquals(1, examsUsing("R1", day, slot, result.getScheduledExams()),
                        "room R1 on day " + day + " slot " + slot);
            }
        }
    }

    @Test
    void examSchedulerFallsBackToBacktracking() {
        SchedulingResult result = new ExamScheduler().generateSchedule(greedyTrap(), ONE_SEAT, TRAP_CONFIG);

        assertTrue(result.isSuccess(), result.getMessage());
        assertTrue(result.getMessage().contains("Backtracking"), result.getMessage());
        assertValidAndComplete(result, greedyTrap(), TRAP_CONFIG);
    }

    @Test
    void examSchedulerUsesGreedyWhenItIsEnough() {
        List<Course> courses = List.of(course("A", 60, "s1"), course("B", 60, "s2"));
        SchedulingResult result = new ExamScheduler()
                .generateSchedule(courses, List.of(room("R1", 5)), new SchedulingConfig(1, 2, 60));

        assertTrue(result.isSuccess(), result.getMessage());
        assertTrue(result.getMessage().contains("Greedy"), result.getMessage());
    }

    // ---------- impossible inputs ----------

    /**
     * 2 days x 3 slots, one room. CC shares a student with both CA and CB (2-slot exams):
     * 2 + free slot + 1 = 4 > 3, so CC needs its own day, and CA + CB (4 slots) cannot share
     * the other day. The feasibility check cannot see this, so backtracking must search and fail.
     */
    private static List<Course> hiddenImpossible() {
        return List.of(
                course("CA", 120, "s2"),
                course("CB", 120, "s1"),
                course("CC", 60, "s1", "s2"));
    }

    @Test
    void backtrackingReportsFailureWhenNoScheduleExists() {
        List<Classroom> rooms = List.of(room("R1", 3));
        SchedulingConfig config = new SchedulingConfig(2, 3, 60);
        assertTrue(new FeasibilityChecker(2, 3, 60).check(hiddenImpossible(), rooms).isFeasible());

        SchedulingResult result = new ExamScheduler().generateSchedule(hiddenImpossible(), rooms, config);

        assertFalse(result.isSuccess());
        assertTrue(result.getScheduledExams().isEmpty());
        assertTrue(result.getMessage().contains("No valid schedule"), result.getMessage());
    }

    @Test
    void obviouslyImpossibleInputIsRejectedByTheFeasibilityCheck() {
        // one student, three exams, one day -> never more than 2 per day
        List<Course> courses = List.of(course("A", 60, "s1"), course("B", 60, "s1"), course("C", 60, "s1"));
        SchedulingResult result = new ExamScheduler()
                .generateSchedule(courses, List.of(room("R1", 5)), new SchedulingConfig(1, 6, 60));

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("at least 2"), result.getMessage());
    }

    @Test
    void invalidInputsAreRejected() {
        SchedulingConfig config = new SchedulingConfig(1, 4, 60);
        Course a = course("A", 60, "s1");

        assertFalse(new ExamScheduler().generateSchedule(List.of(a), List.of(), config).isSuccess());
        assertFalse(new ExamScheduler().generateSchedule(List.of(a, course("A", 60, "s2")),
                List.of(room("R1", 5)), config).isSuccess());
        assertFalse(new ExamScheduler().generateSchedule(List.of(new Course("EMPTY", 60)),
                List.of(room("R1", 5)), config).isSuccess());
    }

    // ---------- helpers ----------

    private static Course course(String code, int minutes, String... studentIds) {
        Course c = new Course(code, minutes);
        for (String id : studentIds) {
            c.addStudent(new Student(id));
        }
        return c;
    }

    private static Classroom room(String id, int capacity) {
        return new Classroom(id, capacity);
    }

    /** Every course scheduled once, every student seated once per exam, and no hard constraint broken. */
    private static void assertValidAndComplete(SchedulingResult result, List<Course> courses, SchedulingConfig config) {
        List<Exam> exams = result.getScheduledExams();
        assertEquals(courses.size(), exams.size());

        Set<String> codes = new HashSet<>();
        for (Exam exam : exams) {
            assertTrue(codes.add(exam.getCourse().getCourseCode()), "scheduled twice: " + exam);
            Set<String> seated = new HashSet<>();
            for (ClassroomAssignment a : exam.getClassroomAssignments()) {
                for (Student s : a.getStudents()) {
                    assertTrue(seated.add(s.getStudentId()), s + " seated twice in " + exam);
                }
            }
            assertEquals(exam.getCourse().getStudentCount(), seated.size(), "not everyone seated in " + exam);
        }

        ValidationReport report = new ScheduleValidator(config.getSlotDurationMinutes(), config.getSlotsPerDay())
                .validateSchedule(exams);
        assertTrue(report.isValid(), report.toString());
    }

    private static int examsUsing(String roomId, int day, int slot, List<Exam> exams) {
        int count = 0;
        for (Exam e : exams) {
            if (e.occupiesSlot(day, slot) && e.usesClassroom(roomId)) {
                count++;
            }
        }
        return count;
    }
}

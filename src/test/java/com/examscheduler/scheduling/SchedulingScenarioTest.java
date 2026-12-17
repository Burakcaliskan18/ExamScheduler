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
class SchedulingScenarioTest {

    @Test
    void greedySchedulesAnEasyInput() {

        List<Course> courses = List.of(
                course("MATH", 60, "s1", "s2"),
                course("PHYS", 120, "s1", "s3"),
                course("CHEM", 60, "s2", "s3"));

        List<Classroom> rooms = List.of(room("R1", 5));

        SchedulingConfig config = new SchedulingConfig(2, 4, 60);

        SchedulingResult result = new GreedyScheduler()
                .schedule(courses, rooms, config);

        assertTrue(result.isSuccess(), result.getMessage());
        assertValidAndComplete(result, courses, config);
    }

    @Test
    void largeExamIsSplitAcrossClassrooms() {

        Course big = course("BIG", 60, "s1", "s2", "s3", "s4", "s5");

        SchedulingConfig config = new SchedulingConfig(1, 1, 60);

        SchedulingResult result = new GreedyScheduler()
                .schedule(
                        List.of(big),
                        List.of(room("R1", 3), room("R2", 3)),
                        config);

        assertTrue(result.isSuccess(), result.getMessage());

        assertValidAndComplete(result, List.of(big), config);

        assertEquals(2, result.getScheduledExams()
                .get(0).getClassroomAssignments().size());
    }

    @Test
    void backtrackingSolvesTheGreedyTrap() {

        assertTrue(new FeasibilityChecker(2, 4, 60)
                .check(greedyTrap(), TRAP_ROOM).isFeasible());

        SchedulingResult result = new BacktrackingScheduler()
                .schedule(greedyTrap(), TRAP_ROOM, TRAP_CONFIG);

        assertTrue(result.isSuccess(), result.getMessage());

        assertValidAndComplete(result, greedyTrap(), TRAP_CONFIG);
    }

    @Test
    void backtrackingReportsFailureWhenNoScheduleExists() {

        List<Classroom> rooms = List.of(room("R1", 3));

        SchedulingConfig config = new SchedulingConfig(2, 3, 60);

        assertTrue(new FeasibilityChecker(2, 3, 60)
                .check(hiddenImpossible(), rooms).isFeasible());

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(hiddenImpossible(), rooms, config);

        assertFalse(result.isSuccess());

        assertTrue(result.getScheduledExams().isEmpty());

        assertTrue(result.getMessage().contains("No valid schedule"),
                result.getMessage());
    }

    @Test
    void denseConflictsFitAtTheKnownMinimum() {

        List<Course> courses = new ArrayList<>();

        for (int i = 0; i < 8; i++) {
            courses.add(course(
                    "C" + i, 60, "shared", "unique" + i));
        }

        List<Classroom> rooms = List.of(
                room("R1", 10),
                room("R2", 10));

        SchedulingConfig config = new SchedulingConfig(4, 3, 60);

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(courses, rooms, config);

        assertTrue(result.isSuccess(), result.getMessage());

        assertValidAndComplete(result, courses, config);

        SchedulingResult impossible = new ExamScheduler()
                .generateSchedule(
                        courses,
                        rooms,
                        new SchedulingConfig(3, 3, 60));

        assertFalse(impossible.isSuccess());

        assertTrue(impossible.getScheduledExams().isEmpty());
    }

    @Test
    void mixedDurationsRequireAFreeSlotBetweenConflictingExams() {

        List<Course> courses = List.of(
                course("LONG", 120, "s1", "s2"),
                course("SHORT", 60, "s1", "s3"));

        SchedulingConfig config = new SchedulingConfig(1, 4, 60);

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(
                        courses,
                        List.of(room("R1", 10)),
                        config);

        assertTrue(result.isSuccess(), result.getMessage());

        assertValidAndComplete(result, courses, config);

        assertFalse(new ExamScheduler().generateSchedule(
                courses,
                List.of(room("R1", 10)),
                new SchedulingConfig(1, 3, 60)).isSuccess());
    }

    @Test
    void insufficientTotalRoomCapacityIsRejected() {

        List<Course> courses = List.of(
                course("BIG", 60, "s1", "s2", "s3", "s4",
                        "s5", "s6", "s7", "s8"));

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(
                        courses,
                        List.of(room("R1", 4), room("R2", 3)),
                        new SchedulingConfig(2, 3, 60));

        assertFalse(result.isSuccess());

        assertTrue(result.getScheduledExams().isEmpty());
    }

    @Test
    void insufficientTotalRoomTimeIsRejected() {

        List<Course> courses = List.of(
                course("A", 60, "a"),
                course("B", 60, "b"),
                course("C", 60, "c"),
                course("D", 60, "d"));

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(
                        courses,
                        List.of(room("R1", 10)),
                        new SchedulingConfig(1, 3, 60));

        assertFalse(result.isSuccess());

        assertTrue(result.getScheduledExams().isEmpty());
    }

    @Test
    void differentSlotLengthsProduceCorrectExamDurations() {

        for (int minutes : new int[]{30, 45, 60, 90}) {

            List<Course> courses = List.of(
                    course("A", 90, "s1"));

            SchedulingConfig config =
                    new SchedulingConfig(1, 3, minutes);

            SchedulingResult result = new ExamScheduler()
                    .generateSchedule(
                            courses,
                            List.of(room("R1", 10)),
                            config);

            assertTrue(result.isSuccess(), result.getMessage());

            assertValidAndComplete(result, courses, config);
        }
    }

    @Test
    void largerDatasetSchedulesAllStudents() {

        List<Course> courses = new ArrayList<>();

        for (int i = 0; i < 60; i++) {

            Course c = new Course("C" + i, 60);

            for (int j = 0; j < 40; j++) {

                c.addStudent(new Student(
                        "S" + i + "_" + j));
            }

            courses.add(c);
        }

        List<Classroom> rooms = List.of(
                room("R1", 40),
                room("R2", 40),
                room("R3", 40));

        SchedulingConfig config = new SchedulingConfig(4, 5, 60);

        long start = System.nanoTime();

        SchedulingResult result = new ExamScheduler()
                .generateSchedule(courses, rooms, config);

        long elapsed = TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - start);

        assertTrue(result.isSuccess(), result.getMessage());

        assertValidAndComplete(result, courses, config);

        System.out.println(
                "60 courses, 2400 registrations: " + elapsed + " ms");
    }

    @Test
    void shuffledInputsProduceValidSchedules() {

        for (int seed = 1; seed <= 5; seed++) {

            List<Course> courses = new ArrayList<>();

            for (int i = 0; i < 12; i++) {

                courses.add(course(
                        "C" + i,
                        60,
                        "group" + (i / 3),
                        "unique" + i));
            }

            Collections.shuffle(courses, new Random(seed));

            SchedulingConfig config =
                    new SchedulingConfig(2, 3, 60);

            SchedulingResult result = new ExamScheduler()
                    .generateSchedule(
                            courses,
                            List.of(
                                    room("R1", 10),
                                    room("R2", 10),
                                    room("R3", 10),
                                    room("R4", 10)),
                            config);

            assertTrue(result.isSuccess(),
                    "seed " + seed + ": " + result.getMessage());

            assertValidAndComplete(result, courses, config);
        }
    }
}

final class SchedulingTestSupport {

    private SchedulingTestSupport() {}

    static final List<Classroom> TRAP_ROOM =
            List.of(room("R1", 4));

    static final SchedulingConfig TRAP_CONFIG =
            new SchedulingConfig(2, 4, 60);

    static List<Course> tightOneRoom() {

        return List.of(
                course("CA", 60, "s3"),
                course("CB", 120, "s1"),
                course("CC", 60, "s3"),
                course("CD", 60, "s1"),
                course("CE", 60, "s1"));
    }

    static List<Course> greedyTrap() {

        return List.of(
                course("CA", 120, "s3"),
                course("CB", 60, "s1", "s3"),
                course("CC", 60, "s2"),
                course("CD", 60, "s1", "s2"),
                course("CE", 120, "s1"));
    }

    static List<Course> hiddenImpossible() {

        return List.of(
                course("CA", 120, "s2"),
                course("CB", 120, "s1"),
                course("CC", 60, "s1", "s2"));
    }

    static Course course(
            String code, int minutes, String... studentIds) {

        Course c = new Course(code, minutes);

        for (String id : studentIds) {
            c.addStudent(new Student(id));
        }

        return c;
    }

    static Classroom room(String id, int capacity) {

        return new Classroom(id, capacity);
    }

    static void assertValidAndComplete(
            SchedulingResult result,
            List<Course> courses,
            SchedulingConfig config) {

        assertTrue(result.isSuccess(), result.getMessage());

        List<Exam> exams = result.getScheduledExams();

        assertEquals(courses.size(), exams.size());

        Map<String, Course> expected = new HashMap<>();

        for (Course c : courses) {
            expected.put(c.getCourseCode(), c);
        }

        Set<String> codes = new HashSet<>();

        for (Exam exam : exams) {

            String code = exam.getCourse().getCourseCode();

            assertTrue(codes.add(code),
                    "Course scheduled twice: " + code);

            assertTrue(expected.containsKey(code),
                    "Unexpected course: " + code);

            assertTrue(exam.getDay() >= 1
                    && exam.getDay() <= config.getNumberOfDays());

            assertTrue(exam.getStartSlot() >= 1
                    && exam.getEndSlot() <= config.getSlotsPerDay());

            assertEquals(
                    (expected.get(code).getExamDurationMinutes()
                            + config.getSlotDurationMinutes() - 1)
                            / config.getSlotDurationMinutes(),
                    exam.getRequiredSlots());

            Set<String> seated = new HashSet<>();

            for (ClassroomAssignment assignment :
                    exam.getClassroomAssignments()) {

                for (Student student : assignment.getStudents()) {

                    assertTrue(seated.add(student.getStudentId()),
                            "Duplicate student: " + student);
                }
            }

            Set<String> expectedStudents = new HashSet<>();

            for (Student student :
                    expected.get(code).getStudents()) {

                expectedStudents.add(student.getStudentId());
            }

            assertEquals(expectedStudents, seated);
        }

        assertEquals(expected.keySet(), codes);

        ValidationReport report = new ScheduleValidator(
                config.getSlotDurationMinutes(),
                config.getSlotsPerDay())
                .validateSchedule(exams);

        assertTrue(report.isValid(), report.toString());
    }

    static int examsUsing(
            String roomId,
            int day,
            int slot,
            List<Exam> exams) {

        int count = 0;

        for (Exam e : exams) {

            if (e.occupiesSlot(day, slot)
                    && e.usesClassroom(roomId)) {
                count++;
            }
        }

        return count;
    }
}

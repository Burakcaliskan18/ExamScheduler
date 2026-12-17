package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;
import com.examscheduler.scheduling.BacktrackingScheduler;
import com.examscheduler.scheduling.ExamScheduler;
import com.examscheduler.scheduling.SchedulingConfig;
import com.examscheduler.scheduling.SchedulingResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Compares the real code with a brute-force search on many tiny random inputs.
 *
 * The brute force tries every (day, start slot) for every course and checks the hard rules
 * with its own simple code, independent of the constraint classes. So for each input it knows
 * for certain whether a valid schedule exists. Then:
 * - FeasibilityChecker must never call a solvable input impossible (it only reports real problems).
 * - BacktrackingScheduler and ExamScheduler must find a schedule exactly when one exists.
 * - Every schedule they return must pass the brute-force rule check and ScheduleValidator.
 *
 * Rooms are kept simple so that time is the only question: either one large room
 * (no two exams may overlap at all) or one large room per course (rooms never limit anything).
 */
@Timeout(value = 120, unit = TimeUnit.SECONDS)
public class BruteForceComparisonTest {

    private static final int SLOT_MINUTES = 60;
    private static final int CASES = 400;

    @Test
    void schedulersAgreeWithBruteForceWithEnoughRooms() {
        compareOnRandomInputs(false, 11L);
    }

    @Test
    void schedulersAgreeWithBruteForceWithOneSharedRoom() {
        compareOnRandomInputs(true, 22L);
    }

    @Test
    void bruteForceItselfFollowsTheRules() {
        // Sanity check of the reference: one student, three 1-slot exams, one day of 6 slots.
        // At most 2 exams per day, so no schedule exists; with 2 days one does.
        List<Course> courses = List.of(course("A", 60, "s1"), course("B", 60, "s1"), course("C", 60, "s1"));
        assertTrue(bruteForce(courses, 1, 6, false) == null);
        assertTrue(bruteForce(courses, 2, 6, false) != null);

        // Two exams of one student on the same day need a free slot between them.
        List<Course> two = List.of(course("A", 60, "s1"), course("B", 60, "s1"));
        assertTrue(bruteForce(two, 1, 2, false) == null);
        assertTrue(bruteForce(two, 1, 3, false) != null);

        // A 2-slot exam does not fit into a 1-slot day.
        assertTrue(bruteForce(List.of(course("L", 120, "s1")), 3, 1, false) == null);
    }

    // ---------- comparison ----------

    private static void compareOnRandomInputs(boolean oneRoom, long seed) {
        Random random = new Random(seed);
        int solvable = 0;
        int unsolvable = 0;

        for (int i = 0; i < CASES; i++) {
            int days = 1 + random.nextInt(2);
            int slotsPerDay = 2 + random.nextInt(5);   // 2..6, so 3 exams + 2 gaps can fit in a day
            List<Course> courses = randomCourses(random);
            List<Classroom> rooms = rooms(courses, oneRoom);
            SchedulingConfig config = new SchedulingConfig(days, slotsPerDay, SLOT_MINUTES);
            String input = describe(courses, days, slotsPerDay, oneRoom);

            boolean exists = bruteForce(courses, days, slotsPerDay, oneRoom) != null;
            if (exists) {
                solvable++;
            } else {
                unsolvable++;
            }

            FeasibilityReport feasibility = new FeasibilityChecker(days, slotsPerDay, SLOT_MINUTES)
                    .check(courses, rooms);
            if (exists && !feasibility.isFeasible()) {
                fail("FeasibilityChecker rejected a solvable input: " + input + "\n" + feasibility.getSummary());
            }

            SchedulingResult backtracking = new BacktrackingScheduler().schedule(courses, rooms, config);
            checkResult("BacktrackingScheduler", backtracking, exists, courses, config, oneRoom, input);

            SchedulingResult full = new ExamScheduler().generateSchedule(courses, rooms, config);
            checkResult("ExamScheduler", full, exists, courses, config, oneRoom, input);
        }

        // Make sure the random inputs really cover both answers.
        assertTrue(solvable > CASES / 10, "too few solvable cases: " + solvable);
        assertTrue(unsolvable > CASES / 10, "too few unsolvable cases: " + unsolvable);
    }

    private static void checkResult(String who, SchedulingResult result, boolean exists, List<Course> courses,
                                    SchedulingConfig config, boolean oneRoom, String input) {
        if (exists && !result.isSuccess()) {
            fail(who + " found no schedule, but one exists: " + input + "\nMessage: " + result.getMessage());
        }
        if (!exists && result.isSuccess()) {
            fail(who + " returned a schedule, but none is valid: " + input);
        }
        if (!result.isSuccess()) {
            return;
        }

        List<Exam> exams = result.getScheduledExams();
        assertEquals(courses.size(), exams.size(), who + " missed a course: " + input);

        List<Course> placedCourses = new ArrayList<>();
        int[] days = new int[exams.size()];
        int[] starts = new int[exams.size()];
        for (int i = 0; i < exams.size(); i++) {
            Exam exam = exams.get(i);
            placedCourses.add(exam.getCourse());
            days[i] = exam.getDay();
            starts[i] = exam.getStartSlot();
            assertEquals(slots(exam.getCourse()), exam.getEndSlot() - exam.getStartSlot() + 1,
                    who + " gave " + exam + " the wrong length: " + input);
            assertEveryoneSeatedOnce(exam, who, input);
        }
        assertTrue(followsRules(placedCourses, days, starts, config.getSlotsPerDay(), oneRoom),
                who + " returned a schedule that breaks a rule: " + input + "\n" + exams);

        ValidationReport report = new ScheduleValidator(SLOT_MINUTES, config.getSlotsPerDay()).validateSchedule(exams);
        assertTrue(report.isValid(), who + " schedule failed ScheduleValidator: " + input + "\n" + report);
    }

    private static void assertEveryoneSeatedOnce(Exam exam, String who, String input) {
        Set<String> seated = new HashSet<>();
        for (ClassroomAssignment a : exam.getClassroomAssignments()) {
            for (Student s : a.getStudents()) {
                assertTrue(seated.add(s.getStudentId()), who + " seated " + s + " twice: " + input);
            }
        }
        assertEquals(exam.getCourse().getStudentCount(), seated.size(),
                who + " did not seat everyone in " + exam + ": " + input);
    }

    // ---------- brute force (independent of the constraint classes) ----------

    /** Returns one valid {day, start} per course, or null when no valid schedule exists. */
    static int[][] bruteForce(List<Course> courses, int days, int slotsPerDay, boolean oneRoom) {
        int n = courses.size();
        int[] day = new int[n];
        int[] start = new int[n];
        return search(0, courses, day, start, days, slotsPerDay, oneRoom) ? new int[][]{day, start} : null;
    }

    private static boolean search(int index, List<Course> courses, int[] day, int[] start,
                                  int days, int slotsPerDay, boolean oneRoom) {
        if (index == courses.size()) {
            return followsRules(courses, day, start, slotsPerDay, oneRoom);
        }
        for (int d = 1; d <= days; d++) {
            for (int s = 1; s <= slotsPerDay; s++) {
                day[index] = d;
                start[index] = s;
                if (search(index + 1, courses, day, start, days, slotsPerDay, oneRoom)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The hard rules, written as plainly as possible. */
    private static boolean followsRules(List<Course> courses, int[] day, int[] start, int slotsPerDay, boolean oneRoom) {
        int n = courses.size();
        for (int i = 0; i < n; i++) {
            if (start[i] + slots(courses.get(i)) - 1 > slotsPerDay) {
                return false; // exam runs past the end of the day
            }
        }
        for (int i = 0; i < n; i++) {
            int endI = start[i] + slots(courses.get(i)) - 1;
            for (int j = i + 1; j < n; j++) {
                if (day[i] != day[j]) {
                    continue;
                }
                int endJ = start[j] + slots(courses.get(j)) - 1;
                boolean overlap = start[i] <= endJ && start[j] <= endI;
                boolean shared = shareStudent(courses.get(i), courses.get(j));
                if (oneRoom && overlap) {
                    return false; // the single room is already in use
                }
                if (shared && (overlap || start[j] == endI + 1 || start[i] == endJ + 1)) {
                    return false; // same student: overlap, or no free slot between exams
                }
            }
        }
        Set<String> students = new HashSet<>();
        for (Course c : courses) {
            for (Student s : c.getStudents()) {
                students.add(s.getStudentId());
            }
        }
        for (String id : students) {
            for (int d : new HashSet<>(toList(day))) {
                int count = 0;
                for (int i = 0; i < n; i++) {
                    if (day[i] == d && courses.get(i).hasStudent(id)) {
                        count++;
                    }
                }
                if (count > 2) {
                    return false; // more than two exams in one day
                }
            }
        }
        return true;
    }

    // ---------- input generation ----------

    private static List<Course> randomCourses(Random random) {
        int courseCount = 2 + random.nextInt(4);   // 2..5 courses
        int studentCount = 1 + random.nextInt(4);  // 1..4 students
        List<Course> courses = new ArrayList<>();
        for (int c = 0; c < courseCount; c++) {
            Course course = new Course("C" + c, random.nextInt(3) == 0 ? 120 : 60);
            for (int s = 1; s <= studentCount; s++) {
                if (random.nextInt(2) == 0) {
                    course.addStudent(new Student("s" + s));
                }
            }
            if (course.getStudentCount() == 0) {
                course.addStudent(new Student("s" + (1 + random.nextInt(studentCount))));
            }
            courses.add(course);
        }
        return courses;
    }

    private static List<Classroom> rooms(List<Course> courses, boolean oneRoom) {
        int seats = 0;
        for (Course c : courses) {
            seats = Math.max(seats, c.getStudentCount());
        }
        List<Classroom> rooms = new ArrayList<>();
        int count = oneRoom ? 1 : courses.size();
        for (int i = 1; i <= count; i++) {
            rooms.add(new Classroom("R" + i, seats));
        }
        return rooms;
    }

    // ---------- helpers ----------

    private static int slots(Course course) {
        return (course.getExamDurationMinutes() + SLOT_MINUTES - 1) / SLOT_MINUTES;
    }

    private static boolean shareStudent(Course a, Course b) {
        for (Student s : a.getStudents()) {
            if (b.hasStudent(s.getStudentId())) {
                return true;
            }
        }
        return false;
    }

    private static List<Integer> toList(int[] values) {
        List<Integer> list = new ArrayList<>();
        for (int v : values) {
            list.add(v);
        }
        return list;
    }

    private static Course course(String code, int minutes, String... studentIds) {
        Course c = new Course(code, minutes);
        for (String id : studentIds) {
            c.addStudent(new Student(id));
        }
        return c;
    }

    private static String describe(List<Course> courses, int days, int slotsPerDay, boolean oneRoom) {
        StringBuilder sb = new StringBuilder(days + " days x " + slotsPerDay + " slots, "
                + (oneRoom ? "one room" : "room per course") + ", courses:");
        for (Course c : courses) {
            sb.append(' ').append(c.getCourseCode()).append('(').append(c.getExamDurationMinutes()).append("m:");
            for (Student s : c.getStudents()) {
                sb.append(' ').append(s.getStudentId());
            }
            sb.append(')');
        }
        return sb.toString();
    }
}

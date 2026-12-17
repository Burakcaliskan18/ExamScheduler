package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.model.Student;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Quick check, run BEFORE the scheduler, for inputs where no valid schedule can exist
 * (SRS 2.2.1.10: inform the user and suggest more days or slots instead of searching forever).
 *
 * Every rule here is a necessary condition, so a reported problem is always real.
 * The opposite is not true: an input can pass and the scheduler may still find no solution.
 *
 * Rules:
 *  1. Exam length   - an exam needs more slots than one day has.
 *  2. Room capacity - a course has more students than all classrooms together can seat.
 *  3. Student load  - a student has more exams than the exam period can hold for them
 *                     (at most 2 per day, and only 1 per day if two of their exams cannot
 *                     fit on one day with the required free slot between them).
 *  4. Room time     - the exams need more classroom-slots in total than the rooms offer.
 *  5. Clash group   - a group of courses where EVERY pair shares a student (a "clique").
 *                     Any two of them on the same day need a free slot between them, so
 *                     only a few fit in one day; the group then needs a minimum number of days.
 *                     (The instructor's sample data is one big clash group of 20 courses.)
 */
public class FeasibilityChecker {
    private static final int MAX_DAILY_EXAMS = MaxExamsPerDayConstraint.getMaxDailyExams();

    private final int numberOfDays;
    private final int slotsPerDay;
    private final ExamDurationSlotConstraint duration;

    public FeasibilityChecker(int numberOfDays, int slotsPerDay, int slotDurationMinutes) {
        if (numberOfDays <= 0) {
            throw new IllegalArgumentException("Number of days must be positive: " + numberOfDays);
        }
        this.numberOfDays = numberOfDays;
        this.slotsPerDay = slotsPerDay;
        this.duration = new ExamDurationSlotConstraint(slotDurationMinutes, slotsPerDay); // validates both
    }

    public FeasibilityReport check(List<Course> courses, List<Classroom> classrooms) {
        FeasibilityReport report = new FeasibilityReport();
        List<Course> courseList = courses == null ? Collections.emptyList() : courses;
        List<Integer> capacities = sortedCapacities(classrooms);

        Map<String, Integer> requiredSlots = new TreeMap<>(); // courseCode -> slots, only valid courses
        // Courses with the same problem are reported together in one line, so a message
        // does not repeat the same sentence for every course.
        Map<ExamLength, List<String>> tooLong = new LinkedHashMap<>();
        List<Course> overfull = new ArrayList<>();
        int totalSeats = 0;
        for (int c : capacities) {
            totalSeats += c;
        }
        for (Course course : courseList) {
            Integer slots = checkExamLength(course, tooLong, report);
            if (slots != null) {
                requiredSlots.put(course.getCourseCode(), slots);
            }
            if (studentCount(course) > totalSeats) {
                overfull.add(course);
            }
        }
        reportTooLongExams(tooLong, report);
        reportOverfullCourses(overfull, totalSeats, report);
        checkStudentLoad(courseList, requiredSlots, report);
        checkRoomTime(courseList, requiredSlots, capacities, report);
        checkClashGroups(courseList, requiredSlots, report);
        return report;
    }

    // ---------- rule 1: exam length ----------

    /** An exam length that is too long for a day; courses with the same length are grouped. */
    private record ExamLength(int slots, int minutes) {
    }

    /**
     * Returns the exam's required slots, or null when the course cannot be scheduled at all.
     * Exams that are longer than a day are collected in {@code tooLong} and reported together later.
     */
    private Integer checkExamLength(Course course, Map<ExamLength, List<String>> tooLong, FeasibilityReport report) {
        String code = course.getCourseCode();
        int minutes = course.getExamDurationMinutes();
        if (minutes <= 0) {
            report.addProblem(new ConstraintViolation(ConstraintType.EXAM_DURATION_SLOT, code, null, null, 0, 0,
                    "Course " + code + " has an invalid exam duration (" + minutes + " minutes)."));
            return null;
        }
        int slots = duration.calculateRequiredSlots(minutes);
        if (slots > slotsPerDay) {
            tooLong.computeIfAbsent(new ExamLength(slots, minutes), k -> new ArrayList<>()).add(code);
            return null;
        }
        return slots;
    }

    private void reportTooLongExams(Map<ExamLength, List<String>> tooLong, FeasibilityReport report) {
        for (Map.Entry<ExamLength, List<String>> entry : tooLong.entrySet()) {
            ExamLength length = entry.getKey();
            List<String> codes = entry.getValue();
            String need = plural(length.slots(), "slot") + " (" + length.minutes() + " minutes), but a day has only "
                    + plural(slotsPerDay, "slot") + ".";
            String message = codes.size() == 1
                    ? "Course " + codes.get(0) + " needs " + need
                    : codes.size() + " courses (" + listed(codes) + ") need " + need;
            report.addProblem(new ConstraintViolation(ConstraintType.EXAM_DURATION_SLOT,
                    codes.size() == 1 ? codes.get(0) : null, null, null, 0, 0, message));
            report.suggestMinimumSlotsPerDay(length.slots());
        }
    }

    // ---------- rule 2: room capacity ----------

    private void reportOverfullCourses(List<Course> overfull, int totalSeats, FeasibilityReport report) {
        if (overfull.isEmpty()) {
            return;
        }
        String message;
        if (overfull.size() == 1) {
            Course course = overfull.get(0);
            message = "Course " + course.getCourseCode() + " has " + plural(studentCount(course), "student")
                    + ", but all classrooms together seat only " + totalSeats + ".";
        } else {
            List<String> described = new ArrayList<>();
            for (Course course : overfull) {
                described.add(course.getCourseCode() + ": " + plural(studentCount(course), "student"));
            }
            message = overfull.size() + " courses (" + listed(described)
                    + ") have more students than all classrooms together seat (" + totalSeats + ").";
        }
        report.addProblem(new ConstraintViolation(ConstraintType.CLASSROOM_CAPACITY,
                overfull.size() == 1 ? overfull.get(0).getCourseCode() : null, null, null, 0, 0, message));
        report.markNeedsMoreClassroomCapacity();
    }

    // ---------- rule 3: student load ----------

    private void checkStudentLoad(List<Course> courses, Map<String, Integer> requiredSlots, FeasibilityReport report) {
        // studentId -> required slots of each of their (schedulable) exams
        Map<String, List<Integer>> examsPerStudent = new TreeMap<>();
        for (Course course : courses) {
            Integer slots = requiredSlots.get(course.getCourseCode());
            if (slots == null) {
                continue; // already reported by rule 1
            }
            for (String id : studentIds(course)) {
                examsPerStudent.computeIfAbsent(id, k -> new ArrayList<>()).add(slots);
            }
        }
        // Students with the same exam count and the same limit are reported together.
        Map<StudentLoad, List<String>> overloaded = new LinkedHashMap<>();
        for (Map.Entry<String, List<Integer>> entry : examsPerStudent.entrySet()) {
            List<Integer> lengths = entry.getValue();
            int perDay = maxExamsPerDayFor(lengths);
            if (lengths.size() > perDay * numberOfDays) {
                overloaded.computeIfAbsent(new StudentLoad(lengths.size(), perDay), k -> new ArrayList<>())
                        .add(entry.getKey());
            }
        }
        for (Map.Entry<StudentLoad, List<String>> entry : overloaded.entrySet()) {
            StudentLoad load = entry.getKey();
            List<String> ids = entry.getValue();
            int capacity = load.perDay() * numberOfDays;
            String reason = load.perDay() < MAX_DAILY_EXAMS
                    ? " (only 1 exam per day fits, because two exams plus the required free slot need more than "
                            + plural(slotsPerDay, "slot") + ")"
                    : " (at most " + MAX_DAILY_EXAMS + " exams per day)";
            String limit = (numberOfDays == 1 ? "1 day allows" : numberOfDays + " days allow")
                    + " at most " + capacity + reason + ".";
            String message = ids.size() == 1
                    ? "Student " + ids.get(0) + " has " + load.exams() + " exams, but " + limit
                    : ids.size() + " students (" + listed(ids) + ") have " + load.exams() + " exams each, but "
                            + limit;
            report.addProblem(new ConstraintViolation(ConstraintType.MAX_EXAMS_PER_DAY, null,
                    ids.size() == 1 ? ids.get(0) : null, null, 0, 0, message));
            report.suggestMinimumDays(ceilDiv(load.exams(), load.perDay()));
        }
    }

    /** How many exams a student has and how many of them fit in one day. */
    private record StudentLoad(int exams, int perDay) {
    }

    /**
     * 2 when the student's two shortest exams fit on one day with a free slot between them,
     * otherwise 1. If the two shortest do not fit together, no other pair does either.
     */
    private int maxExamsPerDayFor(List<Integer> lengths) {
        if (lengths.size() < 2) {
            return MAX_DAILY_EXAMS;
        }
        List<Integer> sorted = new ArrayList<>(lengths);
        Collections.sort(sorted);
        return sorted.get(0) + 1 + sorted.get(1) <= slotsPerDay ? MAX_DAILY_EXAMS : 1;
    }

    // ---------- rule 4: total classroom time ----------

    private void checkRoomTime(List<Course> courses, Map<String, Integer> requiredSlots,
                               List<Integer> capacities, FeasibilityReport report) {
        if (capacities.isEmpty()) {
            return; // rule 2 already reports every course with students
        }
        long needed = 0;
        for (Course course : courses) {
            Integer slots = requiredSlots.get(course.getCourseCode());
            int rooms = minimumRooms(studentCount(course), capacities);
            if (slots == null || rooms < 0) {
                continue; // reported by rule 1 or 2
            }
            needed += (long) slots * rooms;
        }
        long perDay = (long) capacities.size() * slotsPerDay;
        long available = perDay * numberOfDays;
        if (needed > available) {
            report.addProblem(new ConstraintViolation(ConstraintType.CLASSROOM_CONFLICT, null, null, null, 0, 0,
                    "The exams need at least " + needed + " classroom-slots in total, but "
                            + plural(capacities.size(), "classroom") + " x " + plural(numberOfDays, "day") + " x "
                            + plural(slotsPerDay, "slot") + " offer only " + available + "."));
            report.suggestMinimumDays((int) ceilDiv(needed, perDay));
        }
    }

    // ---------- rule 5: clash groups (cliques) ----------

    private void checkClashGroups(List<Course> courses, Map<String, Integer> requiredSlots, FeasibilityReport report) {
        // Only schedulable courses take part; the others are already reported by rule 1.
        List<Course> nodes = new ArrayList<>();
        for (Course c : courses) {
            if (requiredSlots.containsKey(c.getCourseCode())) {
                nodes.add(c);
            }
        }
        int n = nodes.size();
        if (n < 2) {
            return;
        }

        // Conflict graph: courses i and j are connected when they share at least one student.
        Map<String, List<Integer>> coursesOfStudent = new TreeMap<>();
        for (int i = 0; i < n; i++) {
            for (String id : studentIds(nodes.get(i))) {
                coursesOfStudent.computeIfAbsent(id, k -> new ArrayList<>()).add(i);
            }
        }
        BitSet[] adjacent = new BitSet[n];
        for (int i = 0; i < n; i++) {
            adjacent[i] = new BitSet(n);
        }
        for (List<Integer> group : coursesOfStudent.values()) {
            for (int a : group) {
                for (int b : group) {
                    if (a != b) {
                        adjacent[a].set(b);
                    }
                }
            }
        }

        // Grow one clique greedily from every course (most-connected courses first)
        // and keep the one that needs the most days. Any clique gives a valid lower bound.
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingInt((Integer i) -> -adjacent[i].cardinality())
                .thenComparing(i -> nodes.get(i).getCourseCode()));

        List<Integer> bestClique = null;
        int bestDays = 0;
        int bestPerDay = 0;
        for (int seed : order) {
            List<Integer> clique = new ArrayList<>();
            clique.add(seed);
            BitSet candidates = (BitSet) adjacent[seed].clone();
            for (int j : order) {
                if (candidates.get(j)) {
                    clique.add(j);
                    candidates.and(adjacent[j]);
                }
            }
            if (clique.size() < 2) {
                continue;
            }
            List<Integer> lengths = new ArrayList<>();
            for (int i : clique) {
                lengths.add(requiredSlots.get(nodes.get(i).getCourseCode()));
            }
            int perDay = maxClashingExamsPerDay(lengths);
            int days = ceilDiv(clique.size(), perDay);
            if (days > bestDays || (days == bestDays && bestClique != null && clique.size() > bestClique.size())) {
                bestClique = clique;
                bestDays = days;
                bestPerDay = perDay;
            }
        }

        if (bestClique == null || bestDays <= numberOfDays) {
            return;
        }
        List<String> codes = new ArrayList<>();
        for (int i : bestClique) {
            codes.add(nodes.get(i).getCourseCode());
        }
        Collections.sort(codes);
        String perDayText = bestPerDay == 1
                ? "only 1 of them fits in one day"
                : "at most " + bestPerDay + " of them fit in one day";
        report.addProblem(new ConstraintViolation(ConstraintType.CONSECUTIVE_SLOT, null, null, null, 0, 0,
                codes.size() + " courses (" + listed(codes) + ") all share students with each other. With "
                        + plural(slotsPerDay, "slot") + " per day, " + perDayText
                        + " (a free slot is needed between them), so at least " + plural(bestDays, "day")
                        + " are needed."));
        report.suggestMinimumDays(bestDays);
    }

    /**
     * How many exams that pairwise share students fit in one day: the shortest exams placed
     * one after another with a free slot in between. Using the shortest ones keeps this an
     * upper bound, so the resulting minimum number of days is never too high.
     */
    private int maxClashingExamsPerDay(List<Integer> lengths) {
        List<Integer> sorted = new ArrayList<>(lengths);
        Collections.sort(sorted);
        int used = 0;
        int count = 0;
        for (int length : sorted) {
            int next = used + (count > 0 ? 1 : 0) + length;
            if (next > slotsPerDay) {
                break;
            }
            used = next;
            count++;
        }
        return Math.max(count, 1);
    }

    /**
     * Fewest classrooms whose capacities cover the students (largest rooms first), at least 1
     * because every exam is held in one or more classrooms. Returns -1 when even all rooms are not enough.
     */
    static int minimumRooms(int students, List<Integer> capacitiesDescending) {
        int seats = 0;
        int rooms = 0;
        for (int capacity : capacitiesDescending) {
            if (seats >= students && rooms > 0) {
                break;
            }
            seats += capacity;
            rooms++;
        }
        return seats >= students && rooms > 0 ? rooms : -1;
    }

    // ---------- helpers ----------

    private static List<Integer> sortedCapacities(List<Classroom> classrooms) {
        List<Integer> capacities = new ArrayList<>();
        if (classrooms != null) {
            for (Classroom room : classrooms) {
                if (room != null && room.getCapacity() > 0) {
                    capacities.add(room.getCapacity());
                }
            }
        }
        capacities.sort(Collections.reverseOrder());
        return capacities;
    }

    private static Set<String> studentIds(Course course) {
        Set<String> ids = new HashSet<>();
        if (course.getStudents() != null) {
            for (Student s : course.getStudents()) {
                if (s != null && s.getStudentId() != null) {
                    ids.add(s.getStudentId());
                }
            }
        }
        return ids;
    }

    private static int studentCount(Course course) {
        return studentIds(course).size();
    }

    /** "1 slot", "2 slots". */
    static String plural(long count, String word) {
        return count + " " + word + (count == 1 ? "" : "s");
    }

    /** The first five items, then "and N more": keeps messages short for large groups. */
    static String listed(List<String> items) {
        if (items.size() <= 5) {
            return String.join(", ", items);
        }
        return String.join(", ", items.subList(0, 5)) + " and " + (items.size() - 5) + " more";
    }

    private static int ceilDiv(int a, int b) {
        return (a + b - 1) / b;
    }

    private static long ceilDiv(long a, long b) {
        return (a + b - 1) / b;
    }
}

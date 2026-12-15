package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.model.Student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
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
        for (Course course : courseList) {
            Integer slots = checkExamLength(course, report);
            if (slots != null) {
                requiredSlots.put(course.getCourseCode(), slots);
            }
            checkRoomCapacity(course, capacities, report);
        }
        checkStudentLoad(courseList, requiredSlots, report);
        checkRoomTime(courseList, requiredSlots, capacities, report);
        return report;
    }

    // ---------- rule 1: exam length ----------

    /** Returns the exam's required slots, or null when the course cannot be scheduled at all. */
    private Integer checkExamLength(Course course, FeasibilityReport report) {
        String code = course.getCourseCode();
        int minutes = course.getExamDurationMinutes();
        if (minutes <= 0) {
            report.addProblem(new ConstraintViolation(ConstraintType.EXAM_DURATION_SLOT, code, null, null, 0, 0,
                    "Course " + code + " has an invalid exam duration (" + minutes + " minutes)."));
            return null;
        }
        int slots = duration.calculateRequiredSlots(minutes);
        if (slots > slotsPerDay) {
            report.addProblem(new ConstraintViolation(ConstraintType.EXAM_DURATION_SLOT, code, null, null, 0, 0,
                    "Course " + code + " needs " + slots + " slots (" + minutes + " minutes) but a day has only "
                            + slotsPerDay + " slots."));
            report.suggestMinimumSlotsPerDay(slots);
            return null;
        }
        return slots;
    }

    // ---------- rule 2: room capacity ----------

    private void checkRoomCapacity(Course course, List<Integer> capacities, FeasibilityReport report) {
        int students = studentCount(course);
        int total = 0;
        for (int c : capacities) {
            total += c;
        }
        if (students > total) {
            report.addProblem(new ConstraintViolation(ConstraintType.CLASSROOM_CAPACITY, course.getCourseCode(),
                    null, null, 0, 0,
                    "Course " + course.getCourseCode() + " has " + students
                            + " students but all classrooms together seat only " + total + "."));
            report.markNeedsMoreClassroomCapacity();
        }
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
        for (Map.Entry<String, List<Integer>> entry : examsPerStudent.entrySet()) {
            List<Integer> lengths = entry.getValue();
            int perDay = maxExamsPerDayFor(lengths);
            int capacity = perDay * numberOfDays;
            if (lengths.size() > capacity) {
                String reason = perDay < MAX_DAILY_EXAMS
                        ? " (only 1 exam per day fits, because two exams plus the required free slot need more than "
                                + slotsPerDay + " slots)"
                        : " (at most " + MAX_DAILY_EXAMS + " exams per day)";
                report.addProblem(new ConstraintViolation(ConstraintType.MAX_EXAMS_PER_DAY, null, entry.getKey(),
                        null, 0, 0,
                        "Student " + entry.getKey() + " has " + lengths.size() + " exams but " + numberOfDays
                                + " day(s) allow at most " + capacity + reason + "."));
                report.suggestMinimumDays(ceilDiv(lengths.size(), perDay));
            }
        }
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
                    "The exams need at least " + needed + " classroom-slots in total but " + capacities.size()
                            + " classroom(s) x " + numberOfDays + " day(s) x " + slotsPerDay
                            + " slot(s) offer only " + available + "."));
            report.suggestMinimumDays((int) ceilDiv(needed, perDay));
        }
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

    private static int ceilDiv(int a, int b) {
        return (a + b - 1) / b;
    }

    private static long ceilDiv(long a, long b) {
        return (a + b - 1) / b;
    }
}

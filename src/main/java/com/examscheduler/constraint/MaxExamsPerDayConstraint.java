package com.examscheduler.constraint;

import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * SRS 2.2.1.6 (customer hard rule): no student takes more than two exams on the same day.
 */
public class MaxExamsPerDayConstraint implements Constraint {
    private static final int MAX_DAILY_EXAMS = 2;

    public static int getMaxDailyExams() {
        return MAX_DAILY_EXAMS;
    }

    @Override
    public ConstraintType getType() {
        return ConstraintType.MAX_EXAMS_PER_DAY;
    }

    @Override
    public boolean isSatisfied(Exam candidateExam, List<Exam> scheduledExams) {
        if (!ExamUtils.isPlaced(candidateExam)) {
            return true;
        }
        int day = candidateExam.getDay();
        // How many exams each candidate student already has on that day.
        Map<String, Integer> counts = new HashMap<>();
        for (String id : ExamUtils.studentIds(candidateExam)) {
            counts.put(id, 0);
        }
        for (Exam other : ExamUtils.others(candidateExam, scheduledExams)) {
            if (!ExamUtils.isPlaced(other) || other.getDay() != day) {
                continue;
            }
            for (String id : ExamUtils.studentIds(other)) {
                Integer c = counts.get(id);
                if (c != null) {
                    if (c + 1 >= MAX_DAILY_EXAMS) {
                        return false; // candidate would be exam number 3+
                    }
                    counts.put(id, c + 1);
                }
            }
        }
        return true;
    }

    @Override
    public List<ConstraintViolation> validateAll(List<Exam> scheduledExams) {
        List<ConstraintViolation> violations = new ArrayList<>();
        if (scheduledExams == null) {
            return violations;
        }
        // day -> student -> course codes that day (TreeMap for a stable report order)
        Map<Integer, Map<String, List<String>>> byDay = new TreeMap<>();
        for (Exam exam : scheduledExams) {
            if (!ExamUtils.isPlaced(exam)) {
                continue;
            }
            Map<String, List<String>> students = byDay.computeIfAbsent(exam.getDay(), d -> new TreeMap<>());
            for (String id : ExamUtils.studentIds(exam)) {
                students.computeIfAbsent(id, k -> new ArrayList<>()).add(ExamUtils.courseCode(exam));
            }
        }
        for (Map.Entry<Integer, Map<String, List<String>>> day : byDay.entrySet()) {
            for (Map.Entry<String, List<String>> student : day.getValue().entrySet()) {
                List<String> courses = student.getValue();
                if (courses.size() > MAX_DAILY_EXAMS) {
                    violations.add(new ConstraintViolation(getType(), null, student.getKey(), null,
                            day.getKey(), 0,
                            "Student " + student.getKey() + " has " + courses.size()
                                    + " exams on day " + day.getKey() + " " + courses
                                    + " (maximum is " + MAX_DAILY_EXAMS + ")."));
                }
            }
        }
        return violations;
    }

    public int countStudentExamsOnDay(Student student, int day, List<Exam> scheduledExams) {
        if (student == null || scheduledExams == null) {
            return 0;
        }
        int count = 0;
        for (Exam exam : scheduledExams) {
            if (ExamUtils.isPlaced(exam) && exam.getDay() == day
                    && ExamUtils.studentIds(exam).contains(student.getStudentId())) {
                count++;
            }
        }
        return count;
    }
}

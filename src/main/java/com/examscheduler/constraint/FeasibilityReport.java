package com.examscheduler.constraint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of {@link FeasibilityChecker}: the problems that make a schedule impossible
 * with the current data and exam period settings, plus suggested settings to try.
 *
 * Passing the check does NOT guarantee a schedule exists; it only rules out
 * clearly impossible inputs before the scheduler starts searching.
 */
public class FeasibilityReport {
    private static final int SUMMARY_LIMIT = 5;

    private final List<ConstraintViolation> problems = new ArrayList<>();
    private int suggestedMinimumDays;
    private int suggestedMinimumSlotsPerDay;
    private boolean needsMoreClassroomCapacity;

    public boolean isFeasible() {
        return problems.isEmpty();
    }

    public List<ConstraintViolation> getProblems() {
        return Collections.unmodifiableList(problems);
    }

    /** Smallest number of days that removes the day-related problems, or 0 when days are not the issue. */
    public int getSuggestedMinimumDays() {
        return suggestedMinimumDays;
    }

    /** Smallest slots-per-day that removes the exam-length problems, or 0 when slots are not the issue. */
    public int getSuggestedMinimumSlotsPerDay() {
        return suggestedMinimumSlotsPerDay;
    }

    /** True when at least one course has more students than all classrooms together can seat. */
    public boolean needsMoreClassroomCapacity() {
        return needsMoreClassroomCapacity;
    }

    void addProblem(ConstraintViolation problem) {
        problems.add(problem);
    }

    void suggestMinimumDays(int days) {
        suggestedMinimumDays = Math.max(suggestedMinimumDays, days);
    }

    void suggestMinimumSlotsPerDay(int slots) {
        suggestedMinimumSlotsPerDay = Math.max(suggestedMinimumSlotsPerDay, slots);
    }

    void markNeedsMoreClassroomCapacity() {
        needsMoreClassroomCapacity = true;
    }

    /** Short user-facing text for an error dialog: the first few problems and what to change. */
    public String getSummary() {
        if (isFeasible()) {
            return "No obvious problems found. The schedule can be generated.";
        }
        String nl = System.lineSeparator();
        StringBuilder sb = new StringBuilder("A valid exam schedule is not possible with the current settings:");
        for (int i = 0; i < Math.min(SUMMARY_LIMIT, problems.size()); i++) {
            sb.append(nl).append(" - ").append(problems.get(i).getMessage());
        }
        if (problems.size() > SUMMARY_LIMIT) {
            sb.append(nl).append(" - ... and ")
                    .append(FeasibilityChecker.plural(problems.size() - SUMMARY_LIMIT, "more problem")).append('.');
        }
        sb.append(nl).append(nl).append("Suggestions:");
        if (suggestedMinimumDays > 0) {
            sb.append(nl).append(" - Increase the number of exam days to at least ").append(suggestedMinimumDays).append('.');
        }
        if (suggestedMinimumSlotsPerDay > 0) {
            sb.append(nl).append(" - Increase the slots per day to at least ").append(suggestedMinimumSlotsPerDay)
                    .append(", or use a longer slot duration.");
        }
        if (needsMoreClassroomCapacity) {
            sb.append(nl).append(" - Add classrooms or larger classrooms to the classroom file.");
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return getSummary();
    }
}

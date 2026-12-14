package com.examscheduler.constraint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of validating a whole schedule. The schedule is valid exactly when
 * there are no violations.
 */
public class ValidationReport {
    private final List<ConstraintViolation> violations = new ArrayList<>();

    public ValidationReport() {
    }

    /**
     * Kept for compatibility with the design skeleton. {@code valid} is derived
     * from the violations, so the flag is ignored when they disagree.
     */
    public ValidationReport(boolean valid, List<ConstraintViolation> violations) {
        if (violations != null) {
            this.violations.addAll(violations);
        }
    }

    public boolean isValid() {
        return violations.isEmpty();
    }

    public List<ConstraintViolation> getViolations() {
        return Collections.unmodifiableList(violations);
    }

    public void addViolation(ConstraintViolation violation) {
        if (violation != null) {
            violations.add(violation);
        }
    }

    public void addViolations(List<ConstraintViolation> more) {
        if (more != null) {
            more.forEach(this::addViolation);
        }
    }

    public List<ConstraintViolation> getViolationsOfType(ConstraintType type) {
        List<ConstraintViolation> result = new ArrayList<>();
        for (ConstraintViolation v : violations) {
            if (v.getType() == type) {
                result.add(v);
            }
        }
        return result;
    }

    @Override
    public String toString() {
        if (isValid()) {
            return "Valid schedule (0 constraint violations).";
        }
        StringBuilder sb = new StringBuilder(violations.size() + " constraint violation(s):");
        for (ConstraintViolation v : violations) {
            sb.append(System.lineSeparator()).append(" - ").append(v);
        }
        return sb.toString();
    }
}

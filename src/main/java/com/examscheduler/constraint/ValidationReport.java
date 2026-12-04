package com.examscheduler.constraint;

import java.util.List;

public class ValidationReport {
    private boolean valid;
    private List<ConstraintViolation> violations;

    public ValidationReport(boolean valid, List<ConstraintViolation> violations) {
    }

    public boolean isValid() {
        return false;
    }

    public List<ConstraintViolation> getViolations() {
        return null;
    }

    public void addViolation(ConstraintViolation violation) {
    }
}
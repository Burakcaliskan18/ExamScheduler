package com.examscheduler.scheduling;

import com.examscheduler.model.Exam;
import java.util.List;

public class SchedulingResult {

    private final boolean success;
    private final List<Exam> scheduledExams;
    private final String message;

    public SchedulingResult(boolean success,
                            List<Exam> scheduledExams,
                            String message) {
        this.success = success;
        this.scheduledExams = scheduledExams;
        this.message = message;
    }

    public boolean isSuccess() {
        throw new UnsupportedOperationException();
    }

    public List<Exam> getScheduledExams() {
        throw new UnsupportedOperationException();
    }

    public String getMessage() {
        throw new UnsupportedOperationException();
    }
}

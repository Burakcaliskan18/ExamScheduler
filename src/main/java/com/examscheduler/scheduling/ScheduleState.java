package com.examscheduler.scheduling;

import com.examscheduler.model.Exam;
import java.util.ArrayList;
import java.util.List;

public class ScheduleState {

    private final List<Exam> scheduledExams;

    public ScheduleState() {
        this.scheduledExams = new ArrayList<>();
    }

    public void addExam(Exam exam) {
        throw new UnsupportedOperationException();
    }

    public void removeExam(Exam exam) {
        throw new UnsupportedOperationException();
    }

    public List<Exam> getScheduledExams() {
        throw new UnsupportedOperationException();
    }

    public int getScheduledExamCount() {
        throw new UnsupportedOperationException();
    }

    public void clear() {
        throw new UnsupportedOperationException();
    }
}

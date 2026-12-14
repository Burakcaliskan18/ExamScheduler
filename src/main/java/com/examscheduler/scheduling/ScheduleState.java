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
        if(exam == null){
            throw new IllegalArgumentException("Exam can not be null");
        }
        scheduledExams.add(exam);
    }

    public void removeExam(Exam exam) {
        if(exam == null){
            throw new IllegalArgumentException("Exam can not be null");
        }
        scheduledExams.remove(exam);
    }

    public List<Exam> getScheduledExams() {
        return List.copyOf(scheduledExams);
    }

    public int getScheduledExamCount() {
        return scheduledExams.size();
    }

    public void clear() {
        scheduledExams.clear();
    }
}

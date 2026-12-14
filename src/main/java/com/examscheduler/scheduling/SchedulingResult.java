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
        if(scheduledExams == null){
            throw new IllegalArgumentException("Scheduled exam list can not be null");
        }
        if(message == null){
            throw new IllegalArgumentException("Message can not be null");
        }

        this.success = success;
        this.scheduledExams = List.copyOf(scheduledExams);
        this.message = message;
    }

    public boolean isSuccess() {
       return success;
    }

    public List<Exam> getScheduledExams() {
        return scheduledExams;
    }

    public String getMessage() {
       return message;
    }
}

package com.examscheduler.query;

import com.examscheduler.model.Exam;
import com.examscheduler.model.Classroom;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ScheduleQueryService {

    private final List<Exam> exams;

    public ScheduleQueryService(List<Exam> exams) {
        this.exams = exams;
    }

    public List<Exam> getClassroomSchedule(String classroomId) {
        throw new UnsupportedOperationException();
    }

    public List<Exam> getStudentSchedule(String studentId) {
        throw new UnsupportedOperationException();
    }

    public Optional<Exam> getCourseSchedule(String courseCode) {
        throw new UnsupportedOperationException();
    }

    public Map<Integer, List<Exam>> getDaySchedule(int day) {
        throw new UnsupportedOperationException();
    }

    public Optional<Classroom> getStudentClassroom(String studentId, String courseCode) {
        throw new UnsupportedOperationException();
    }
}
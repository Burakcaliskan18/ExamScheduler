package com.examscheduler.data;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;

import java.io.File;
import java.util.List;

public class DataValidator {

    public List<ValidationError> validateFile(File file) {
        return null;
    }

    public List<ValidationError> validateClassroomLine(String fileName, String line, int lineNumber) {
        return null;
    }

    public List<ValidationError> validateCourseLine(String fileName, String line, int lineNumber) {
        return null;
    }

    public List<ValidationError> validateEnrollmentLine(String fileName, String line, int lineNumber, List<Course> courses) {
        return null;
    }

    public boolean isDuplicateClassroom(String classroomId, List<Classroom> classrooms) {
        return false;
    }

    public boolean isDuplicateCourse(String courseCode, List<Course> courses) {
        return false;
    }
}

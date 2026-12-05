package com.examscheduler.data;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;

import java.util.List;
import java.util.Optional;

public class DataRepository {
    private List<Classroom> classrooms;
    private List<Course> courses;
    private List<Exam> schedule;

    public void replaceClassrooms(List<Classroom> classrooms) {
    }

    public void replaceCourses(List<Course> courses) {
    }

    public List<Classroom> getClassrooms() {
        return null;
    }

    public List<Course> getCourses() {
        return null;
    }

    public List<Student> getStudents() {
        return null;
    }

    public Optional<Classroom> findClassroomById(String classroomId) {
        return Optional.empty();
    }

    public Optional<Course> findCourseByCode(String courseCode) {
        return Optional.empty();
    }

    public Optional<Student> findStudentById(String studentId) {
        return Optional.empty();
    }

    public void saveSchedule(List<Exam> schedule) {
    }

    public List<Exam> getSchedule() {
        return null;
    }

    public void invalidateSchedule() {
    }

    public boolean hasRequiredData() {
        return false;
    }

    public void clear() {
    }

    public boolean hasSchedule() {
        return false;
    }

    public boolean isEmpty() {
        return false;
    }
}

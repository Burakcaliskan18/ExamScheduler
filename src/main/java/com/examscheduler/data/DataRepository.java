package com.examscheduler.data;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DataRepository {
    private List<Classroom> classrooms = new ArrayList<>();

    private List<Course> courses = new ArrayList<>();

    private List<Student> students = new ArrayList<>();

    private List<Exam> schedule = new ArrayList<>();

    public void replaceClassrooms(List<Classroom> classrooms) {
        this.classrooms = classrooms == null ? new ArrayList<>() : new ArrayList<>(classrooms);
        invalidateSchedule();
    }

    public void replaceCourses(List<Course> courses) {
        this.courses = courses == null ? new ArrayList<>() : new ArrayList<>(courses);
        invalidateSchedule();
    }

    public void replaceStudents(List<Student> students) {
        this.students = students == null ? new ArrayList<>() : new ArrayList<>(students);
        invalidateSchedule();
    }

    public List<Classroom> getClassrooms() {
        return Collections.unmodifiableList(classrooms);
    }

    public List<Course> getCourses() {
        return Collections.unmodifiableList(courses);
    }

    public List<Student> getStudents() {
        Map<String, Student> unique = new LinkedHashMap<>();
        for (Student s : students) {
            unique.putIfAbsent(s.getStudentId(), s);
        }

        for (Course c : courses) {
            for (Student s : c.getStudents()) {
                unique.putIfAbsent(s.getStudentId(), s);
            }
        }

        return new ArrayList<>(unique.values());
    }

    public Optional<Classroom> findClassroomById(String classroomId) {
        if (classroomId == null) {
            return Optional.empty();
        }

        String id = classroomId.trim();
        return classrooms.stream().filter(c -> c.getClassroomId().equalsIgnoreCase(id)).findFirst();
    }

    public Optional<Course> findCourseByCode(String courseCode) {
        if (courseCode == null) {
            return Optional.empty();
        }

        String code = courseCode.trim();
        return courses.stream().filter(c -> c.getCourseCode().equalsIgnoreCase(code)).findFirst();
    }

    public Optional<Student> findStudentById(String studentId) {
        if (studentId == null) {
            return Optional.empty();
        }

        String id = studentId.trim();
        for (Student s : students) {
            if (s.getStudentId().equalsIgnoreCase(id)) {
                return Optional.of(s);
            }
        }

        for (Course c : courses) {
            for (Student s : c.getStudents()) {
                if (s.getStudentId().equalsIgnoreCase(id)) {
                    return Optional.of(s);
                }
            }
        }

        return Optional.empty();
    }

    public List<Course> findCoursesOfStudent(String studentId) {
        List<Course> result = new ArrayList<>();
        for (Course c : courses) {
            if (c.hasStudent(studentId)) {
                result.add(c);
            }
        }

        return result;
    }

    public void saveSchedule(List<Exam> schedule) {
        this.schedule = schedule == null ? new ArrayList<>() : new ArrayList<>(schedule);
    }

    public List<Exam> getSchedule() {
        return Collections.unmodifiableList(schedule);
    }

    public void invalidateSchedule() {
        schedule = new ArrayList<>();
    }

    public boolean hasRequiredData() {
        if (classrooms.isEmpty() || courses.isEmpty()) {
            return false;
        }

        for (Course c : courses) {
            if (c.getStudentCount() > 0) {
                return true;
            }
        }

        return false;
    }

    public void clear() {
        classrooms = new ArrayList<>();
        courses = new ArrayList<>();
        students = new ArrayList<>();
        schedule = new ArrayList<>();
    }

    public boolean hasSchedule() {
        return !schedule.isEmpty();
    }

    public boolean isEmpty() {
        return classrooms.isEmpty() && courses.isEmpty() && students.isEmpty() && schedule.isEmpty();
    }
}

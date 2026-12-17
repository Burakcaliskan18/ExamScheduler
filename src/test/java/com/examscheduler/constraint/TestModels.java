package com.examscheduler.constraint;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Short factory methods that build real model objects for the constraint tests.
 * All exams assume 60-minute slots.
 */
final class TestModels {

    private TestModels() {
    }

    static Student student(String id) {
        return new Student(id);
    }

    static Classroom room(String id, int capacity) {
        return new Classroom(id, capacity);
    }

    static Course course(String code, int durationMinutes, String... studentIds) {
        Course c = new Course(code, durationMinutes);
        for (String id : studentIds) {
            c.addStudent(student(id));
        }
        return c;
    }

    /** Exam placed on day/startSlot (0/0 means "not placed"), requiredSlots computed from 60-minute slots. */
    static Exam exam(Course course, int day, int startSlot) {
        int required = (course.getExamDurationMinutes() + 59) / 60;
        Exam e = new Exam(course, required);
        e.assignTime(day, startSlot);
        return e;
    }

    /** Put all students of the exam's course into the given rooms, filling them in order (the last room takes the rest). */
    static Exam inRooms(Exam exam, Classroom... rooms) {
        List<Student> students = new ArrayList<>(exam.getCourse().getStudents());
        List<ClassroomAssignment> assignments = new ArrayList<>();
        int index = 0;
        for (int r = 0; r < rooms.length; r++) {
            boolean last = r == rooms.length - 1;
            int take = last ? students.size() - index : Math.min(rooms[r].getCapacity(), students.size() - index);
            assignments.add(new ClassroomAssignment(rooms[r], students.subList(index, index + take)));
            index += take;
        }
        exam.assignClassrooms(assignments);
        return exam;
    }

    static List<Exam> list(Exam... exams) {
        return new ArrayList<>(Arrays.asList(exams));
    }
}

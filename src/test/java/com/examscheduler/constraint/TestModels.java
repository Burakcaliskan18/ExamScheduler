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
 * Test-only stand-ins for the model classes.
 *
 * TEMPORARY: the real model classes (Developer 1) are still skeletons that return
 * null/0, so these subclasses override the getters the constraint package uses.
 * When the real model is implemented, change the factory methods below to
 * create the real classes (new Student(id), new Course(...), etc.) and delete the
 * nested Fake* classes; the tests themselves do not need to change.
 */
final class TestModels {

    private TestModels() {
    }

    // ---------- factory methods used by the tests ----------

    static Student student(String id) {
        return new FakeStudent(id);
    }

    static Classroom room(String id, int capacity) {
        return new FakeClassroom(id, capacity);
    }

    static Course course(String code, int durationMinutes, String... studentIds) {
        FakeCourse c = new FakeCourse(code, durationMinutes);
        for (String id : studentIds) {
            c.addStudent(student(id));
        }
        return c;
    }

    /** Exam placed on day/startSlot, with requiredSlots computed from 60-minute slots. */
    static Exam exam(Course course, int day, int startSlot) {
        int required = (course.getExamDurationMinutes() + 59) / 60;
        FakeExam e = new FakeExam(course, required);
        e.assignTime(day, startSlot);
        return e;
    }

    /** Put all students of the exam's course into the given rooms, filling them in order. */
    static Exam inRooms(Exam exam, Classroom... rooms) {
        List<Student> students = new ArrayList<>(exam.getCourse().getStudents());
        List<ClassroomAssignment> assignments = new ArrayList<>();
        int index = 0;
        for (int r = 0; r < rooms.length; r++) {
            boolean last = r == rooms.length - 1;
            int take = last ? students.size() - index : Math.min(rooms[r].getCapacity(), students.size() - index);
            assignments.add(new FakeAssignment(rooms[r], new ArrayList<>(students.subList(index, index + take))));
            index += take;
        }
        exam.assignClassrooms(assignments);
        return exam;
    }

    static List<Exam> list(Exam... exams) {
        return new ArrayList<>(Arrays.asList(exams));
    }

    // ---------- fakes ----------

    static final class FakeStudent extends Student {
        private final String id;

        FakeStudent(String id) {
            super(id);
            this.id = id;
        }

        @Override public String getStudentId() { return id; }
        @Override public boolean equals(Object o) { return o instanceof Student s && id.equals(s.getStudentId()); }
        @Override public int hashCode() { return id.hashCode(); }
        @Override public String toString() { return id; }
    }

    static final class FakeClassroom extends Classroom {
        private final String id;
        private final int capacity;

        FakeClassroom(String id, int capacity) {
            super(id, capacity);
            this.id = id;
            this.capacity = capacity;
        }

        @Override public String getClassroomId() { return id; }
        @Override public int getCapacity() { return capacity; }
        @Override public boolean canFit(int n) { return n <= capacity; }
        @Override public String toString() { return id; }
    }

    static final class FakeCourse extends Course {
        private final String code;
        private final int duration;
        private final List<Student> students = new ArrayList<>();

        FakeCourse(String code, int duration) {
            super(code, duration);
            this.code = code;
            this.duration = duration;
        }

        @Override public String getCourseCode() { return code; }
        @Override public int getExamDurationMinutes() { return duration; }
        @Override public List<Student> getStudents() { return students; }
        @Override public int getStudentCount() { return students.size(); }
        @Override public void addStudent(Student s) { students.add(s); }
        @Override public boolean hasStudent(String id) {
            return students.stream().anyMatch(s -> s.getStudentId().equals(id));
        }
        @Override public String toString() { return code; }
    }

    static final class FakeAssignment extends ClassroomAssignment {
        private final Classroom room;
        private final List<Student> students;

        FakeAssignment(Classroom room, List<Student> students) {
            super(room, students);
            this.room = room;
            this.students = students;
        }

        @Override public Classroom getClassroom() { return room; }
        @Override public List<Student> getStudents() { return students; }
        @Override public int getStudentCount() { return students.size(); }
    }

    static final class FakeExam extends Exam {
        private final Course course;
        private final int requiredSlots;
        private int day;
        private int startSlot;
        private List<ClassroomAssignment> assignments = new ArrayList<>();

        FakeExam(Course course, int requiredSlots) {
            super(course, requiredSlots);
            this.course = course;
            this.requiredSlots = requiredSlots;
        }

        @Override public Course getCourse() { return course; }
        @Override public int getDay() { return day; }
        @Override public int getStartSlot() { return startSlot; }
        @Override public int getEndSlot() { return startSlot + requiredSlots - 1; }
        @Override public int getRequiredSlots() { return requiredSlots; }
        @Override public List<ClassroomAssignment> getClassroomAssignments() { return assignments; }
        @Override public void assignTime(int day, int startSlot) { this.day = day; this.startSlot = startSlot; }
        @Override public void assignClassrooms(List<ClassroomAssignment> a) { this.assignments = a; }
        @Override public boolean isScheduled() { return day > 0 && startSlot > 0; }
        @Override public String toString() { return course + "@d" + day + "s" + startSlot; }
    }
}

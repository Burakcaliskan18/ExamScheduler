package com.examscheduler.query;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.model.Course;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleQueryServiceTest {

    private ScheduleQueryService queryService;
    private List<Exam> exams;

    private Classroom classroom1;
    private Classroom classroom2;
    private Classroom classroom3;

    private Student student1;
    private Student student2;
    private Student student3;

    private Exam exam1;
    private Exam exam2;
    private Exam exam3;
    private Exam exam4;
    private Exam unscheduledExam;

    @BeforeEach
    void setUp() {

        classroom1 = new Classroom("C101", 20);
        classroom2 = new Classroom("C102", 30);
        classroom3 = new Classroom("C103", 70);

        student1 = new Student("STD001");
        student2 = new Student("STD002");
        student3 = new Student("STD003");

        // Multi-slot exam using two classrooms.
        exam1 = createExam(
                "CE301", 2, 1, 1,
                List.of(
                        new ClassroomAssignment(
                                classroom1, List.of(student1)),
                        new ClassroomAssignment(
                                classroom2, List.of(student2))
                ));

        // Another exam on the same day.
        exam2 = createExam(
                "CE302", 1, 1, 4,
                List.of(
                        new ClassroomAssignment(
                                classroom1, List.of(student1))
                ));

        // Exam on a different day.
        exam3 = createExam(
                "CE303", 1, 2, 1,
                List.of(
                        new ClassroomAssignment(
                                classroom2, List.of(student1))
                ));

        // Exam sharing a time slot with exam1.
        exam4 = createExam(
                "CE304", 1, 1, 1,
                List.of(
                        new ClassroomAssignment(
                                classroom3, List.of(student3))
                ));

        // Exam without a time or classroom assignment.
        Course course5 = new Course("CE305", 60);
        course5.addStudent(student1);

        unscheduledExam = new Exam(course5, 1);

        // Store exams in non-chronological order.
        exams = new ArrayList<>(
                List.of(exam3, exam2, exam4, exam1, unscheduledExam));

        queryService = new ScheduleQueryService(exams);
    }

    /**
     * Creates a scheduled exam with classroom assignments.
     */
    private Exam createExam(
            String courseCode,
            int requiredSlots,
            int day,
            int startSlot,
            List<ClassroomAssignment> assignments) {

        Course course = new Course(
                courseCode, requiredSlots * 60);

        // Register assigned students in the course.
        for (ClassroomAssignment assignment : assignments) {
            for (Student student : assignment.getStudents()) {
                course.addStudent(student);
            }
        }

        Exam exam = new Exam(course, requiredSlots);

        exam.assignTime(day, startSlot);
        exam.assignClassrooms(assignments);

        return exam;
    }

    @Test
    void classroomScheduleContainsCorrectExams() {

        List<Exam> result =
                queryService.getClassroomSchedule("C101");

        assertEquals(2, result.size());
        assertTrue(result.contains(exam1));
        assertTrue(result.contains(exam2));
        assertFalse(result.contains(exam3));
        assertFalse(result.contains(exam4));
    }

    @Test
    void classroomScheduleIsChronologicallySorted() {

        assertEquals(
                List.of(exam1, exam2),
                queryService.getClassroomSchedule("C101"));

        assertEquals(
                List.of(exam1, exam3),
                queryService.getClassroomSchedule("C102"));
    }

    @Test
    void studentScheduleContainsCorrectExams() {

        List<Exam> result =
                queryService.getStudentSchedule("STD001");

        assertEquals(3, result.size());
        assertTrue(result.contains(exam1));
        assertTrue(result.contains(exam2));
        assertTrue(result.contains(exam3));
        assertFalse(result.contains(exam4));
    }

    @Test
    void studentScheduleIsChronologicallySorted() {

        assertEquals(
                List.of(exam1, exam2, exam3),
                queryService.getStudentSchedule("STD001"));
    }

    @Test
    void courseScheduleReturnsCorrectExam() {

        assertSame(
                exam1,
                queryService.getCourseSchedule("CE301")
                        .orElseThrow());
    }

    @Test
    void unknownCourseReturnsEmptyOptional() {

        assertTrue(
                queryService.getCourseSchedule("CE999").isEmpty());
    }

    @Test
    void dayScheduleContainsOnlyExamsOfRequestedDay() {

        Map<Integer, List<Exam>> result =
                queryService.getDaySchedule(2);

        assertEquals(1, result.size());
        assertEquals(List.of(exam3), result.get(1));
    }

    @Test
    void multiSlotExamAppearsInEveryOccupiedSlot() {

        Map<Integer, List<Exam>> result =
                queryService.getDaySchedule(1);

        assertTrue(result.get(1).contains(exam1));
        assertTrue(result.get(2).contains(exam1));
        assertFalse(result.get(4).contains(exam1));

        // A multi-classroom exam must not appear twice.
        assertEquals(
                1L,
                result.get(1).stream()
                        .filter(exam -> exam == exam1)
                        .count());
    }

    @Test
    void multipleExamsCanAppearInSameSlot() {

        Map<Integer, List<Exam>> result =
                queryService.getDaySchedule(1);

        List<Exam> slot1Exams = result.get(1);

        assertEquals(2, slot1Exams.size());
        assertTrue(slot1Exams.contains(exam1));
        assertTrue(slot1Exams.contains(exam4));
    }

    @Test
    void dayScheduleSlotsAreSorted() {

        Map<Integer, List<Exam>> result =
                queryService.getDaySchedule(1);

        assertEquals(
                List.of(1, 2, 4),
                new ArrayList<>(result.keySet()));
    }

    @Test
    void studentClassroomReturnsCorrectClassroom() {

        assertSame(
                classroom1,
                queryService.getStudentClassroom("STD001", "CE301")
                        .orElseThrow());

        assertSame(
                classroom2,
                queryService.getStudentClassroom("STD002", "CE301")
                        .orElseThrow());
    }

    @Test
    void unassignedStudentReturnsEmptyOptional() {

        assertTrue(
                queryService.getStudentClassroom("STD003", "CE301")
                        .isEmpty());
    }

    @Test
    void unscheduledExamsAreExcluded() {

        assertFalse(
                queryService.getStudentSchedule("STD001")
                        .contains(unscheduledExam));

        assertTrue(
                queryService.getCourseSchedule("CE305").isEmpty());

        assertTrue(
                queryService.getDaySchedule(0).isEmpty());

        assertTrue(
                queryService.getStudentClassroom("STD001", "CE305")
                        .isEmpty());
    }

    @Test
    void emptyExamListReturnsEmptyResults() {

        ScheduleQueryService emptyService =
                new ScheduleQueryService(List.of());

        assertTrue(
                emptyService.getClassroomSchedule("C101").isEmpty());

        assertTrue(
                emptyService.getStudentSchedule("STD001").isEmpty());

        assertTrue(
                emptyService.getCourseSchedule("CE301").isEmpty());

        assertTrue(
                emptyService.getDaySchedule(1).isEmpty());

        assertTrue(
                emptyService.getStudentClassroom("STD001", "CE301")
                        .isEmpty());
    }

    @Test
    void originalExamListOrderIsNotModified() {

        List<Exam> originalOrder = new ArrayList<>(exams);

        queryService.getClassroomSchedule("C101");
        queryService.getStudentSchedule("STD001");
        queryService.getCourseSchedule("CE301");
        queryService.getDaySchedule(1);
        queryService.getStudentClassroom("STD001", "CE301");

        assertEquals(originalOrder, exams);
    }
}

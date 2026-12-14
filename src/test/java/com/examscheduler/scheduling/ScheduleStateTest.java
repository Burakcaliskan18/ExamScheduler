package com.examscheduler.scheduling;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.examscheduler.model.Exam;
import com.examscheduler.model.Course;

import java.util.ArrayList;
import java.util.List;

public class ScheduleStateTest {
    @Test
    public void testInitialState(){
        ScheduleState ss = new ScheduleState();
        assertEquals(0 , ss.getScheduledExamCount());
        assertTrue(  ss.getScheduledExams().isEmpty());
    }
    @Test
    public void testAddExam(){
        ScheduleState ss = new ScheduleState();
        Exam exam = new Exam(new Course("CE302",60),1);
        ss.addExam(exam);

        assertEquals(1, ss.getScheduledExamCount());
        assertFalse(ss.getScheduledExams().isEmpty());
        assertSame(exam,ss.getScheduledExams().get(0));
    }
    @Test
    public void testRemoveExam(){
        ScheduleState ss = new ScheduleState();
        Exam exam = new Exam(new Course("CE302",60),1);
        ss.addExam(exam);
        assertEquals(1,ss.getScheduledExamCount());
        ss.removeExam(exam);
        assertEquals(0,ss.getScheduledExamCount());
        assertTrue(ss.getScheduledExams().isEmpty());
    }
    @Test
    public void testRemoveNonExistingExam(){
        ScheduleState ss = new ScheduleState();
        Exam exam1 = new Exam(new Course("CE302",60),1);
        Exam exam2 = new Exam(new Course("CE323",60),1);
        ss.addExam(exam1);
        ss.removeExam(exam2);
        assertEquals(1,ss.getScheduledExamCount());
        assertSame(exam1,ss.getScheduledExams().get(0));
    }
    @Test
    public void testAddNullExam(){
        ScheduleState ss = new ScheduleState();
        assertThrows(IllegalArgumentException.class , () -> ss.addExam(null));
        assertEquals(0,ss.getScheduledExamCount());
    }
    @Test
    public void testRemoveNullExam(){
        ScheduleState ss = new ScheduleState();
        Exam exam = new Exam(new Course("CE302",60),1);
        ss.addExam(exam);
        assertThrows(IllegalArgumentException.class , () -> ss.removeExam(null));
        assertEquals(1,ss.getScheduledExamCount());
    }
    @Test
    public void testClear(){
        ScheduleState ss = new ScheduleState();
        Exam exam1 = new Exam(new Course("CE302",60),1);
        Exam exam2 = new Exam(new Course("CE323",60),1);
        Exam exam3 = new Exam(new Course("CE315",60),1);
        ss.addExam(exam1);
        ss.addExam(exam2);
        ss.addExam(exam3);
        assertEquals(3,ss.getScheduledExamCount());
        ss.clear();
        assertEquals(0,ss.getScheduledExamCount());
        assertTrue(ss.getScheduledExams().isEmpty());
    }
    @Test
    public void testUnmodifiableList(){
        ScheduleState ss = new ScheduleState();
        Exam exam = new Exam(new Course("CE302",60),1);
        ss.addExam(exam);
        assertThrows(UnsupportedOperationException.class , () -> ss.getScheduledExams().clear());
        assertEquals(1,ss.getScheduledExamCount());
    }
    @Test
    public void testDefensiveCopy(){
        ScheduleState ss = new ScheduleState();
        Exam exam = new Exam(new Course("CE302",60),1);
        ss.addExam(exam);
        List<Exam> copiedList =  ss.getScheduledExams();
        ss.clear();
        assertEquals(0,ss.getScheduledExamCount());
        assertEquals(1,copiedList.size());
        assertSame(exam , copiedList.get(0));
    }
}

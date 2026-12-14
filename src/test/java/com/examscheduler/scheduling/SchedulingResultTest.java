package com.examscheduler.scheduling;
import com.examscheduler.model.Course;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.examscheduler.model.Exam;
import java.util.List;
import java.util.ArrayList;

public class SchedulingResultTest {
    Exam exam = new Exam(new Course("CE302",60),1);
    SchedulingResult sr = new SchedulingResult(true,List.of(exam),"Success");

    @Test
    public void testSuccessfullResult(){
        assertTrue(sr.isSuccess());
        assertEquals(1,sr.getScheduledExams().size());
        assertSame(exam,sr.getScheduledExams().get(0));
        assertEquals("Success",sr.getMessage());

    }
    @Test
    public void testFailedResults(){
        SchedulingResult sr = new SchedulingResult(false,List.of(),"Failed");
        assertFalse(sr.isSuccess());
        assertEquals(0,sr.getScheduledExams().size());
        assertEquals("Failed",sr.getMessage());
    }
    @Test
    public void testNullExamList(){
        assertThrows(IllegalArgumentException.class , () -> new SchedulingResult(true,null ,"Success"));
    }
    @Test
    public void testNullMessage(){
        assertThrows(IllegalArgumentException.class , () -> new SchedulingResult(true,List.of(exam),null));
    }
    @Test
    public void testDefensiveCopy(){
       List<Exam> originalList = new ArrayList<>();
       originalList.add(exam);
       SchedulingResult sr = new SchedulingResult(true, originalList,"Success");
       originalList.clear();

       assertEquals(0,originalList.size());
       assertEquals(1,sr.getScheduledExams().size());
    }
    @Test
    public void testUnmodifiableList(){
        assertThrows(UnsupportedOperationException.class , () -> sr.getScheduledExams().clear());
    }
    @Test
    public void testNullExamElement(){
        List< Exam > list = new ArrayList<>();
        list.add(exam);
        list.add(null);
        assertThrows(NullPointerException.class , () -> new  SchedulingResult(true,list,"Success") );
    }


}

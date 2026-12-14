package com.examscheduler.scheduling;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class TimeSlotTest {
    @Test
    public void testValidTimeSlot(){
        TimeSlot timeSlot = new TimeSlot(1,2,4);
        assertEquals(1,timeSlot.getDay());
        assertEquals(2,timeSlot.getStartSlot());
        assertEquals(4,timeSlot.getEndSlot());
    }
    @Test
    public void testInvalidDay(){
        assertThrows(IllegalArgumentException.class, () -> new TimeSlot(-1,2,4));
        assertThrows(IllegalArgumentException.class, () -> new TimeSlot(0, 1, 2));
    }
    @Test
    public void testInvalidStartSlot(){
        assertThrows(IllegalArgumentException.class , () -> new TimeSlot(1,-1,4));
        assertThrows(IllegalArgumentException.class,  () -> new TimeSlot(1, 0, 2));
    }
    @Test
    public void testInvalidEndSlots(){
        assertThrows(IllegalArgumentException.class , () -> new TimeSlot(1,2,1));
    }
    @Test
    public void testSingleSlotExam(){
       TimeSlot ts = new TimeSlot(1,2,2);
       assertEquals(1,ts.getDay());
       assertEquals(2,ts.getStartSlot());
       assertEquals(2,ts.getEndSlot());
    }
    @Test
    public void testOneBasedTimeSlot() {
        TimeSlot ts = new TimeSlot(1, 1, 1);
        assertEquals(1, ts.getDay());
        assertEquals(1, ts.getStartSlot());
        assertEquals(1, ts.getEndSlot());
    }



}

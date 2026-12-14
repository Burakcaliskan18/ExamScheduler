package com.examscheduler.scheduling;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class SchedulingConfigTest {
    @Test
    public void testValidConfiguration(){
        SchedulingConfig config = new SchedulingConfig(5,6,60);
        assertEquals(5, config.getNumberOfDays());
        assertEquals(6,config.getSlotsPerDay());
        assertEquals(60,config.getSlotDurationMinutes());
    }

    @Test
    public void testInvalidNumberOfDays(){
        assertThrows(IllegalArgumentException.class, () -> new SchedulingConfig(0,6,60));
        assertThrows(IllegalArgumentException.class, () -> new SchedulingConfig(-1,6,60));
}
    @Test
    public void testInvalidSlotsPerDay(){
        assertThrows(IllegalArgumentException.class, () -> new SchedulingConfig(5,0,60));
        assertThrows(IllegalArgumentException.class, () -> new SchedulingConfig(5,-1,60));
}
    @Test
    public void testInvalidSlotDurationMinutes(){
        assertThrows(IllegalArgumentException.class, () -> new SchedulingConfig(5,6,0));
        assertThrows(IllegalArgumentException.class, () -> new SchedulingConfig(5,6,-1));
}

}

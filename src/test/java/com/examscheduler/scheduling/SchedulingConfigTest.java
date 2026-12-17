
package com.examscheduler.scheduling;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class SchedulingConfigTest {

    @Test
    public void testValidConfiguration() {

        SchedulingConfig config =
                new SchedulingConfig(5, 6, 60);

        assertEquals(5, config.getNumberOfDays());
        assertEquals(6, config.getSlotsPerDay());
        assertEquals(60, config.getSlotDurationMinutes());
        assertEquals(25000L, config.getTimeoutMillis());
    }

    @Test
    public void testInvalidNumberOfDays() {

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(0, 6, 60));

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(-1, 6, 60));
    }

    @Test
    public void testInvalidSlotsPerDay() {

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(5, 0, 60));

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(5, -1, 60));
    }

    @Test
    public void testInvalidSlotDurationMinutes() {

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(5, 6, 0));

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(5, 6, -1));
    }

    @Test
    public void testCustomTimeout() {

        SchedulingConfig config =
                new SchedulingConfig(5, 6, 60, 5000);

        assertEquals(5000L, config.getTimeoutMillis());
    }

    @Test
    public void testInvalidTimeout() {

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(5, 6, 60, 0));

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(5, 6, 60, -1));

        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfig(
                        5, 6, 60, Long.MAX_VALUE));
    }
}

package com.examscheduler.scheduling;

public class SchedulingConfig {

    private final int numberOfDays;
    private final int slotsPerDay;
    private final int slotDurationMinutes;

    public SchedulingConfig(int numberOfDays,
                            int slotsPerDay,
                            int slotDurationMinutes) {
        this.numberOfDays = numberOfDays;
        this.slotsPerDay = slotsPerDay;
        this.slotDurationMinutes = slotDurationMinutes;
    }

    public int getNumberOfDays() {
        throw new UnsupportedOperationException();
    }

    public int getSlotsPerDay() {
        throw new UnsupportedOperationException();
    }

    public int getSlotDurationMinutes() {
        throw new UnsupportedOperationException();
    }
}
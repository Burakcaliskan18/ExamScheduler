package com.examscheduler.scheduling;

public class SchedulingConfig {

    private final int numberOfDays;
    private final int slotsPerDay;
    private final int slotDurationMinutes;

    public SchedulingConfig(int numberOfDays,
                            int slotsPerDay,
                            int slotDurationMinutes) {
        if(numberOfDays <= 0) {
            throw new IllegalArgumentException("Day  numbers cannot be negative or zero !");
        }
        if(slotsPerDay <= 0) {
            throw new IllegalArgumentException("Slot numbers cannot be negative or zero !");
        }
        if(slotDurationMinutes <= 0) {
            throw new IllegalArgumentException("Slot duration minutes cannot be negative or zero !");
        }

        this.numberOfDays = numberOfDays;
        this.slotDurationMinutes = slotDurationMinutes;
        this.slotsPerDay = slotsPerDay;
    }

    public int getNumberOfDays() {
          return numberOfDays;
    }

    public int getSlotsPerDay() {
          return slotsPerDay;
    }

    public int getSlotDurationMinutes() {
          return slotDurationMinutes;
    }
}
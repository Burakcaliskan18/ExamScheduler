
package com.examscheduler.scheduling;

public class SchedulingConfig {

    public static final long DEFAULT_TIMEOUT_MILLIS = 25000L;

    private final int numberOfDays;
    private final int slotsPerDay;
    private final int slotDurationMinutes;
    private final long timeoutMillis;

    public SchedulingConfig(
            int numberOfDays,
            int slotsPerDay,
            int slotDurationMinutes) {

        this(numberOfDays, slotsPerDay, slotDurationMinutes,
                DEFAULT_TIMEOUT_MILLIS);
    }

    public SchedulingConfig(
            int numberOfDays,
            int slotsPerDay,
            int slotDurationMinutes,
            long timeoutMillis) {

        if (numberOfDays <= 0) {
            throw new IllegalArgumentException(
                    "Day numbers cannot be negative or zero!");
        }

        if (slotsPerDay <= 0) {
            throw new IllegalArgumentException(
                    "Slot numbers cannot be negative or zero!");
        }

        if (slotDurationMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Slot duration minutes cannot be negative or zero!");
        }

        if (timeoutMillis <= 0 ||
                timeoutMillis > Long.MAX_VALUE / 1_000_000L) {

            throw new IllegalArgumentException(
                    "Timeout must be positive and within the supported range.");
        }

        this.numberOfDays = numberOfDays;
        this.slotsPerDay = slotsPerDay;
        this.slotDurationMinutes = slotDurationMinutes;
        this.timeoutMillis = timeoutMillis;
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

    public long getTimeoutMillis() {
        return timeoutMillis;
    }
}

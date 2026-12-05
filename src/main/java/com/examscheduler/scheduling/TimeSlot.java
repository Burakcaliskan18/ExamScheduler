package com.examscheduler.scheduling;

public class TimeSlot {

    private final int day;
    private final int startSlot;
    private final int endSlot;

    public TimeSlot(int day, int startSlot, int endSlot) {
        this.day = day;
        this.startSlot = startSlot;
        this.endSlot = endSlot;
    }

    public int getDay() {
        throw new UnsupportedOperationException();
    }

    public int getStartSlot() {
        throw new UnsupportedOperationException();
    }

    public int getEndSlot() {
        throw new UnsupportedOperationException();
    }
}

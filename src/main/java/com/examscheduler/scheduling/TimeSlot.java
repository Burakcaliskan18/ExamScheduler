package com.examscheduler.scheduling;

public class TimeSlot {

    private final int day;
    private final int startSlot;
    private final int endSlot;

    public TimeSlot(int day, int startSlot, int endSlot) {
        if(day<0){
            throw new IllegalArgumentException("Day can not be negative value");
        }
        if(startSlot < 0){
            throw new IllegalArgumentException("Start slot can not be negative value");
        }
        if(endSlot < startSlot){
            throw new IllegalArgumentException("End slot can not be smaller than the startslot value ");
        }
        this.day = day;
        this.startSlot = startSlot;
        this.endSlot = endSlot;
    }

    public int getDay() {
        return day;
    }

    public int getStartSlot() {
        return startSlot;
    }

    public int getEndSlot() {
        return endSlot;
    }
}

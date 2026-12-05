package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class ClassroomOccupancy {

    private final int numberOfDays;
    private final int slotsPerDay;
    private final Map<String, boolean[][]> occupancy;

    public ClassroomOccupancy(List<Classroom> classrooms, int numberOfDays, int slotsPerDay) {
        this.numberOfDays = numberOfDays;
        this.slotsPerDay = slotsPerDay;
        this.occupancy = new HashMap<>();
    }

    public boolean isAvailable(String classroomId, int day, int startSlot, int endSlot) {
        throw new UnsupportedOperationException();
    }

    public void reserve(String classroomId, int day, int startSlot, int endSlot) {
        throw new UnsupportedOperationException();
    }

    public void release(String classroomId, int day, int startSlot, int endSlot) {
        throw new UnsupportedOperationException();
    }

    public void clear() {
        throw new UnsupportedOperationException();
    }
}
package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;

import java.util.List;
import java.util.Optional;

public class ClassroomAllocator {

    private final List<Classroom> classrooms;
    private final ClassroomOccupancy occupancy;

    public ClassroomAllocator(List<Classroom> classrooms, ClassroomOccupancy occupancy) {
        this.classrooms = classrooms;
        this.occupancy = occupancy;
    }

    public List<Classroom> findAvailableClassrooms(int day, int startSlot, int endSlot) {
        throw new UnsupportedOperationException();
    }

    public Optional<List<Classroom>> allocateClassrooms(Course course, int day, int startSlot, int endSlot) {
        throw new UnsupportedOperationException();
    }

    private int calculateTotalCapacity(List<Classroom> classrooms) {
        throw new UnsupportedOperationException();
    }

    public void reserveClassrooms(List<Classroom> classrooms, int day, int startSlot, int endSlot) {
        throw new UnsupportedOperationException();
    }

    public void releaseClassrooms(List<Classroom> classrooms, int day, int startSlot, int endSlot) {
        throw new UnsupportedOperationException();
    }
}
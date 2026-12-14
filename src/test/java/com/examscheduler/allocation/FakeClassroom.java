package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;

/**
 * Temporary classroom implementation used for unit testing
 * until the actual Classroom class is implemented.
 */
class FakeClassroom extends Classroom {

    private final String id;
    private final int capacity;

    public FakeClassroom(String id, int capacity) {
        super(id, capacity);
        this.id = id;
        this.capacity = capacity;
    }

    @Override
    public String getClassroomId() {
        return id;
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    @Override
    public boolean canFit(int studentCount) {
        return studentCount <= capacity;
    }
    @Override
    public boolean equals(Object obj) {
        return this == obj;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }
}
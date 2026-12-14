package com.examscheduler.model;

/**
 * Temporary student implementation used for unit testing
 * until the actual Student implementation is available.
 */
class FakeStudent extends Student {

    private final String id;

    public FakeStudent(String id) {
        super(id);
        this.id = id;
    }

    @Override
    public String getStudentId() {
        return id;
    }
}
package com.examscheduler.allocation;

import com.examscheduler.model.Course;

/**
 * Temporary course implementation used for isolated unit testing.
 */
class FakeCourse extends Course {

    private final int studentCount;

    public FakeCourse(String courseCode, int studentCount) {
        super(courseCode, 60);
        this.studentCount = studentCount;
    }

    @Override
    public int getStudentCount() {
        return studentCount;
    }

}
package com.examscheduler.scheduling;

import com.examscheduler.model.Course;
import com.examscheduler.model.Classroom;
import java.util.List;

public interface SchedulingAlgorithm {

    SchedulingResult schedule(
            List<Course> courses,
            List<Classroom> classrooms,
            SchedulingConfig config);
}

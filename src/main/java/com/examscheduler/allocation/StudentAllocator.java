package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.model.Course;
import com.examscheduler.model.Student;

import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;


/**
 * Distributes the students of a course among
 * the selected classrooms according to their capacities.
 */
public class StudentAllocator {

    /**
     * Assigns each student of a course to exactly one classroom
     * without exceeding classroom capacities.
     *
     * @param course the course whose students will be assigned
     * @param classrooms the classrooms selected for the exam
     * @return the list of classroom assignments
     * @throws IllegalArgumentException if the total capacity
     *         is insufficient or a classroom is repeated
     */
    public List<ClassroomAssignment> assignStudents(Course course, List<Classroom> classrooms) {
        List<Student> students = course.getStudents();
        List<ClassroomAssignment> assignments = new ArrayList<>();

        int totalCapacity = 0;
        Set<String> classroomIds = new HashSet<>();

        // Validate the selected classrooms and calculate total capacity.
        for (Classroom classroom : classrooms) {

            if (!classroomIds.add(classroom.getClassroomId())) {
                throw new IllegalArgumentException(
                        "Duplicate classroom: "
                                + classroom.getClassroomId());
            }

            totalCapacity += classroom.getCapacity();
        }

        // Ensure that all students can be assigned.
        if (totalCapacity < students.size()) {
            throw new IllegalArgumentException(
                    "Insufficient classroom capacity.");
        }

        int studentIndex = 0;

        // Distribute students among the selected classrooms.
        for (Classroom classroom : classrooms) {

            // Stop when all students have been assigned.
            if (studentIndex == students.size()) {
                break;
            }

            List<Student> assignedStudents = new ArrayList<>();

            // Fill the classroom without exceeding its capacity.
            while (assignedStudents.size() < classroom.getCapacity()
                    && studentIndex < students.size()) {

                assignedStudents.add(students.get(studentIndex));
                studentIndex++;
            }

            assignments.add(
                    new ClassroomAssignment(classroom, assignedStudents));
        }

        return assignments;
    }
}
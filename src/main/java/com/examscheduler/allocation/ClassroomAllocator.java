package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
/**
 * Finds feasible classroom allocations and manages
 * classroom reservations during exam scheduling.
 */
public class ClassroomAllocator {

    /** All classrooms in the system. */
    private final List<Classroom> classrooms;

    /** Tracks classroom availability and reservations. */
    private final ClassroomOccupancy occupancy;

    /**
     * Creates a classroom allocator.
     *
     * @param classrooms all classrooms in the system
     * @param occupancy the classroom occupancy tracker
     */
    public ClassroomAllocator(List<Classroom> classrooms, ClassroomOccupancy occupancy) {
        this.classrooms = classrooms;
        this.occupancy = occupancy;
    }

    /**
     * Finds classrooms available throughout the given time range.
     *
     * @param day the exam day
     * @param startSlot the first exam slot
     * @param endSlot the last exam slot, inclusive
     * @return the available classrooms
     */
    public List<Classroom> findAvailableClassrooms(int day, int startSlot, int endSlot) {
        List<Classroom> availableClassrooms = new ArrayList<>();

        for (Classroom classroom : classrooms) {
            if (occupancy.isAvailable(
                    classroom.getClassroomId(),
                    day, startSlot, endSlot)) {

                availableClassrooms.add(classroom);
            }
        }

        return availableClassrooms;
    }

    /**
     * Selects a feasible classroom combination for an exam
     * without reserving the classrooms.
     *
     * @param course the course requiring classrooms
     * @param day the exam day
     * @param startSlot the first exam slot
     * @param endSlot the last exam slot, inclusive
     * @return the selected classrooms, or an empty Optional
     *         if the available capacity is insufficient
     */
    public Optional<List<Classroom>> allocateClassrooms(Course course, int day, int startSlot, int endSlot) {
        int requiredCapacity = course.getStudentCount();

        List<Classroom> availableClassrooms =
                findAvailableClassrooms(day, startSlot, endSlot);

        if (calculateTotalCapacity(availableClassrooms)
                < requiredCapacity) {
            return Optional.empty();
        }

        // Prefer the smallest classroom that can hold the exam.
        availableClassrooms.sort(
                Comparator.comparingInt(Classroom::getCapacity)
        );

        if (requiredCapacity == 0) {
            return Optional.of(List.of());
        }

        for (Classroom classroom : availableClassrooms) {
            if (classroom.getCapacity() >= requiredCapacity) {
                return Optional.of(List.of(classroom));
            }
        }

        // If one classroom is insufficient, combine classrooms.
        availableClassrooms.sort(
                Comparator.comparingInt(Classroom::getCapacity)
                        .reversed()
        );

        List<Classroom> selectedClassrooms = new ArrayList<>();
        int allocatedCapacity = 0;

        for (Classroom classroom : availableClassrooms) {
            selectedClassrooms.add(classroom);
            allocatedCapacity += classroom.getCapacity();

            if (allocatedCapacity >= requiredCapacity) {
                break;
            }
        }

        return Optional.of(selectedClassrooms);
    }

    /**
     * Finds feasible classroom combinations without a time limit.
     */
    public List<List<Classroom>> findFeasibleCombinations(
            Course course, int day, int startSlot, int endSlot) {

        return findFeasibleCombinations(
                course, day, startSlot, endSlot, 0L);
    }

    /**
     * Finds alternative feasible classroom combinations
     * for the backtracking scheduler.
     *
     * This method does not modify classroom occupancy.
     *
     * @param course the course requiring classrooms
     * @param day the exam day
     * @param startSlot the first exam slot
     * @param endSlot the last exam slot, inclusive
     * @param deadline the deadline in nanoseconds,
     *                 or 0L for no time limit
     * @return feasible classroom combinations found
     *         before the deadline
     */
    public List<List<Classroom>> findFeasibleCombinations(
            Course course, int day, int startSlot, int endSlot,
            long deadline) {

        List<List<Classroom>> combinations = new ArrayList<>();

        if (deadline != 0L && System.nanoTime() - deadline >= 0) {
            return combinations;
        }

        List<Classroom> availableClassrooms =
                findAvailableClassrooms(day, startSlot, endSlot);

        int requiredCapacity = course.getStudentCount();

        if (calculateTotalCapacity(availableClassrooms)
                < requiredCapacity) {
            return combinations;
        }

        // Explore smaller classrooms first.
        availableClassrooms.sort(
                Comparator.comparingInt(Classroom::getCapacity)
        );

        generateCombinations(
                availableClassrooms,
                0,
                requiredCapacity,
                0,
                calculateTotalCapacity(availableClassrooms),
                new ArrayList<>(),
                combinations,
                deadline
        );

        return combinations;
    }



    /**
     * Recursively generates feasible classroom combinations.
     *
     * @param availableClassrooms the available classrooms
     * @param index the next classroom index
     * @param requiredCapacity the required exam capacity
     * @param currentCapacity the currently selected capacity
     * @param remainingCapacity the capacity not yet considered
     * @param currentCombination the currently selected classrooms
     * @param combinations the resulting feasible combinations
     * @param deadline the deadline in nanoseconds,
     *                 or 0L for no time limit
     */
    private void generateCombinations(
            List<Classroom> availableClassrooms,
            int index,
            int requiredCapacity,
            int currentCapacity,
            int remainingCapacity,
            List<Classroom> currentCombination,
            List<List<Classroom>> combinations,
            long deadline) {

        // Stop searching when the deadline is reached.
        if (deadline != 0L && System.nanoTime() - deadline >= 0) {
            return;
        }

        // Stop when sufficient capacity has been reached.
        if (currentCapacity >= requiredCapacity) {

            // Reject combinations containing unnecessary rooms.
            for (Classroom classroom : currentCombination) {
                if (currentCapacity - classroom.getCapacity()
                        >= requiredCapacity) {
                    return;
                }
            }

            combinations.add(new ArrayList<>(currentCombination));
            return;
        }

        // Stop if no feasible combination can be formed.
        if (index == availableClassrooms.size()
                || currentCapacity + remainingCapacity
                < requiredCapacity) {
            return;
        }

        Classroom classroom = availableClassrooms.get(index);
        int capacity = classroom.getCapacity();

        // Branch 1: Include the current classroom.
        currentCombination.add(classroom);

        generateCombinations(
                availableClassrooms,
                index + 1,
                requiredCapacity,
                currentCapacity + capacity,
                remainingCapacity - capacity,
                currentCombination,
                combinations,
                deadline
        );

        // Undo the selection before exploring another branch.
        currentCombination.remove(currentCombination.size() - 1);

        // Branch 2: Exclude the current classroom.
        generateCombinations(
                availableClassrooms,
                index + 1,
                requiredCapacity,
                currentCapacity,
                remainingCapacity - capacity,
                currentCombination,
                combinations,
                deadline
        );
    }


    /**
     * Calculates the combined capacity of the given classrooms.
     *
     * @param classrooms the classrooms to evaluate
     * @return the total classroom capacity
     */
    private int calculateTotalCapacity(List<Classroom> classrooms) {
        int totalCapacity = 0;

        for (Classroom classroom : classrooms) {
            totalCapacity += classroom.getCapacity();
        }

        return totalCapacity;
    }

    /**
     * Reserves classrooms throughout the given time range.
     *
     * @param classrooms the classrooms to reserve
     * @param day the exam day
     * @param startSlot the first exam slot
     * @param endSlot the last exam slot, inclusive
     * @throws IllegalStateException if a classroom is unavailable
     * @throws IllegalArgumentException if a classroom is duplicated
     */
    public void reserveClassrooms(List<Classroom> classrooms, int day, int startSlot, int endSlot) {
        Set<String> classroomIds = new HashSet<>();

        // Validate all classrooms before modifying occupancy.
        for (Classroom classroom : classrooms) {

            String classroomId = classroom.getClassroomId();

            if (!classroomIds.add(classroomId)) {
                throw new IllegalArgumentException(
                        "Duplicate classroom: " + classroomId
                );
            }

            if (!occupancy.isAvailable(
                    classroomId, day, startSlot, endSlot)) {

                throw new IllegalStateException(
                        "Classroom is not available: " + classroomId
                );
            }
        }

        for (Classroom classroom : classrooms) {
            occupancy.reserve(
                    classroom.getClassroomId(),
                    day, startSlot, endSlot
            );
        }
    }

    /**
     * Releases classroom reservations during backtracking.
     *
     * @param classrooms the classrooms to release
     * @param day the exam day
     * @param startSlot the first exam slot
     * @param endSlot the last exam slot, inclusive
     * @throws IllegalArgumentException if a classroom ID
     *         or time range is invalid
     */
    public void releaseClassrooms(List<Classroom> classrooms, int day, int startSlot, int endSlot) {
        for (Classroom classroom : classrooms) {
            occupancy.release(
                    classroom.getClassroomId(),
                    day, startSlot, endSlot
            );
        }
    }
}
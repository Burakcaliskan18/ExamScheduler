package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Iterator;
import java.util.NoSuchElementException;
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
    public Iterable<List<Classroom>> findFeasibleCombinations(
            Course course, int day, int startSlot, int endSlot) {

        return findFeasibleCombinations(
                course, day, startSlot, endSlot, 0L);
    }

    /**
     * Generates feasible classroom combinations lazily,
     * without storing all combinations in memory.
     *
     * Combinations with fewer classrooms are explored first.
     * This method does not modify classroom occupancy.
     *
     * @param course the course requiring classrooms
     * @param day the exam day
     * @param startSlot the first exam slot
     * @param endSlot the last exam slot, inclusive
     * @param deadline the deadline in nanoseconds,
     *                 or 0L for no time limit
     * @return an iterable of feasible classroom combinations
     */
    public Iterable<List<Classroom>> findFeasibleCombinations(
            Course course, int day, int startSlot, int endSlot,
            long deadline) {

        if (shouldStop(deadline)) {
            return List.of();
        }

        List<Classroom> availableClassrooms =
                findAvailableClassrooms(day, startSlot, endSlot);

        int requiredCapacity = course.getStudentCount();

        if (requiredCapacity == 0) {
            return List.of(List.of());
        }

        if (calculateTotalCapacity(availableClassrooms)
                < requiredCapacity) {
            return List.of();
        }

        availableClassrooms.sort(
                Comparator.comparingInt(Classroom::getCapacity)
        );

        return () -> new CombinationIterator(
                availableClassrooms,
                requiredCapacity,
                deadline
        );
    }

    /**
     * Checks whether combination generation should stop.
     */
    private boolean shouldStop(long deadline) {
        return Thread.currentThread().isInterrupted()
                || (deadline != 0L
                && System.nanoTime() - deadline >= 0);
    }

    /**
     * Generates feasible classroom combinations one at a time.
     */
    private class CombinationIterator
            implements Iterator<List<Classroom>> {

        private final List<Classroom> rooms;
        private final int requiredCapacity;
        private final long deadline;

        private int combinationSize;
        private int[] indices;
        private List<Classroom> nextCombination;

        private CombinationIterator(
                List<Classroom> rooms,
                int requiredCapacity,
                long deadline) {

            this.rooms = rooms;
            this.requiredCapacity = requiredCapacity;
            this.deadline = deadline;

            combinationSize = findMinimumRoomCount();
            initializeIndices();
        }

        /**
         * Calculates the minimum possible number of rooms.
         */
        private int findMinimumRoomCount() {
            int capacity = 0;
            int count = 0;

            for (int i = rooms.size() - 1; i >= 0; i--) {
                capacity += rooms.get(i).getCapacity();
                count++;

                if (capacity >= requiredCapacity) {
                    return count;
                }
            }

            return rooms.size() + 1;
        }

        /**
         * Initializes the indices for the current combination size.
         */
        private void initializeIndices() {
            if (combinationSize > rooms.size()) {
                indices = null;
                return;
            }

            indices = new int[combinationSize];

            for (int i = 0; i < combinationSize; i++) {
                indices[i] = i;
            }
        }

        /**
         * Advances to the next classroom combination.
         */
        private void advanceIndices() {
            int i = combinationSize - 1;

            while (i >= 0
                    && indices[i] == rooms.size()
                    - combinationSize + i) {
                i--;
            }

            if (i < 0) {
                combinationSize++;
                initializeIndices();
                return;
            }

            indices[i]++;

            for (int j = i + 1; j < combinationSize; j++) {
                indices[j] = indices[j - 1] + 1;
            }
        }

        /**
         * Finds the next feasible combination.
         */
        private void prepareNext() {
            while (indices != null && !shouldStop(deadline)) {

                List<Classroom> combination = new ArrayList<>();
                int capacity = 0;

                for (int index : indices) {
                    Classroom room = rooms.get(index);
                    combination.add(room);
                    capacity += room.getCapacity();
                }

                advanceIndices();

                if (capacity < requiredCapacity) {
                    continue;
                }

                // Reject combinations containing unnecessary rooms.
                boolean minimal = true;

                for (Classroom room : combination) {
                    if (capacity - room.getCapacity()
                            >= requiredCapacity) {
                        minimal = false;
                        break;
                    }
                }

                if (minimal) {
                    nextCombination = combination;
                    return;
                }
            }
        }

        @Override
        public boolean hasNext() {
            if (shouldStop(deadline)) {
                return false;
            }

            if (nextCombination == null) {
                prepareNext();
            }

            return nextCombination != null
                    && !shouldStop(deadline);
        }

        @Override
        public List<Classroom> next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }

            List<Classroom> result = nextCombination;
            nextCombination = null;

            return result;
        }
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
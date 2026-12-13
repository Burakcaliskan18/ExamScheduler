package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * Manages classroom occupancy during the exam scheduling process.
 * Tracks classroom availability and supports reservation,
 * release and reset operations.
 */
public class ClassroomOccupancy {
    /** Total number of exam days. */
    private final int numberOfDays;
    /** Number of time slots per day. */
    private final int slotsPerDay;
    /**
     * Stores an occupancy matrix for each classroom ID.
     * True represents an occupied slot and false represents
     * an available slot.
     */
    private final Map<String, boolean[][]> occupancy;

    /**
     * Initializes the occupancy matrices for all classrooms.
     * All slots are initially available.
     *
     * @param classrooms the list of available classrooms
     * @param numberOfDays the total number of exam days
     * @param slotsPerDay the number of slots per day
     * @throws IllegalArgumentException if the number of days
     *         or slots is not positive
     */
    public ClassroomOccupancy(List<Classroom> classrooms, int numberOfDays, int slotsPerDay) {
        if (numberOfDays <= 0 || slotsPerDay <= 0) {
            throw new IllegalArgumentException(
                    "Days and slots must be positive."
            );
        }

        this.numberOfDays = numberOfDays;
        this.slotsPerDay = slotsPerDay;
        this.occupancy = new HashMap<>();

        for (Classroom classroom : classrooms) {
            occupancy.put(
                    classroom.getClassroomId(),
                    new boolean[numberOfDays][slotsPerDay]
            );
        }
    }

    /**
     * Checks whether a classroom is available throughout
     * the specified slot range.
     *
     * @param classroomId the ID of the classroom
     * @param day the exam day, starting from 1
     * @param startSlot the first slot, starting from 1
     * @param endSlot the last slot, inclusive
     * @return true if all requested slots are available;
     *         false if any slot is occupied or the input is invalid
     */
    public boolean isAvailable(String classroomId, int day, int startSlot, int endSlot) {
        if (!occupancy.containsKey(classroomId)) {
            return false;
        }
        // Check whether the requested time range is valid.
        if (day < 1 || day > numberOfDays ||
                startSlot < 1 || endSlot > slotsPerDay ||
                startSlot > endSlot) {
            return false;
        }

        boolean[][] classroomSlots = occupancy.get(classroomId);

        // Convert day and slot numbers to zero-based indices.
        for (int slot = startSlot; slot <= endSlot; slot++) {
            if (classroomSlots[day - 1][slot - 1]) {
                return false;
            }
        }

        return true;
    }

    /**
     * Reserves a classroom for the specified slot range.
     *
     * @param classroomId the ID of the classroom
     * @param day the exam day, starting from 1
     * @param startSlot the first slot, starting from 1
     * @param endSlot the last slot, inclusive
     * @throws IllegalStateException if the classroom is unavailable
     *         or the requested time range is invalid
     */
    public void reserve(String classroomId, int day, int startSlot, int endSlot) {
        // Check the entire range before changing occupancy.
        if (!isAvailable(classroomId, day, startSlot, endSlot)) {
            throw new IllegalStateException(
                    "Classroom is not available."
            );
        }

        boolean[][] classroomSlots = occupancy.get(classroomId);

        for (int slot = startSlot; slot <= endSlot; slot++) {
            classroomSlots[day - 1][slot - 1] = true;
        }
    }

    /**
     * Releases a classroom reservation for the specified slot range.
     * Used to undo reservations during scheduling and backtracking.
     * The caller must provide the range belonging to the reservation
     * being released.
     *
     * @param classroomId the ID of the classroom
     * @param day the exam day, starting from 1
     * @param startSlot the first slot, starting from 1
     * @param endSlot the last slot, inclusive
     * @throws IllegalArgumentException if the classroom ID
     *         or slot range is invalid
     */
    public void release(String classroomId, int day, int startSlot, int endSlot) {
        if (!occupancy.containsKey(classroomId) ||
                day < 1 || day > numberOfDays ||
                startSlot < 1 || endSlot > slotsPerDay ||
                startSlot > endSlot) {
            throw new IllegalArgumentException(
                    "Invalid classroom or slot range."
            );
        }

        boolean[][] classroomSlots = occupancy.get(classroomId);

        for (int slot = startSlot; slot <= endSlot; slot++) {
            classroomSlots[day - 1][slot - 1] = false;
        }
    }

    /**
     * Resets all classroom occupancy matrices.
     * Preserves the classroom IDs and matrix dimensions.
     */
    public void clear() {
        // Reset reservations without removing classrooms.
        for (boolean[][] classroomSlots : occupancy.values()) {
            for (int day = 0; day < numberOfDays; day++) {
                for (int slot = 0; slot < slotsPerDay; slot++) {
                    classroomSlots[day][slot] = false;
                }
            }
        }
    }
}
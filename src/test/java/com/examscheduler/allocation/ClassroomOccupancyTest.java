package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for classroom availability, reservation,
 * release and reset operations.
 */
public class ClassroomOccupancyTest {

    private ClassroomOccupancy occupancy;
    private FakeClassroom room1;
    private FakeClassroom room2;

    @BeforeEach
    void setUp() {
        room1 = new FakeClassroom("C101", 40);
        room2 = new FakeClassroom("C102", 30);

        occupancy = new ClassroomOccupancy(
                List.of(room1, room2), 3, 4
        );
    }

    @Test
    void allClassroomsAreInitiallyAvailable() {
        for (int day = 1; day <= 3; day++) {
            assertTrue(occupancy.isAvailable("C101", day, 1, 4));
            assertTrue(occupancy.isAvailable("C102", day, 1, 4));
        }
    }

    @Test
    void reservedSlotBecomesUnavailable() {
        occupancy.reserve("C101", 1, 2, 2);

        assertFalse(occupancy.isAvailable("C101", 1, 2, 2));
        assertTrue(occupancy.isAvailable("C101", 1, 1, 1));
        assertTrue(occupancy.isAvailable("C101", 1, 3, 3));
    }

    @Test
    void multiSlotReservationBlocksAllRequestedSlots() {
        occupancy.reserve("C101", 1, 1, 3);

        assertFalse(occupancy.isAvailable("C101", 1, 1, 1));
        assertFalse(occupancy.isAvailable("C101", 1, 2, 2));
        assertFalse(occupancy.isAvailable("C101", 1, 3, 3));
        assertTrue(occupancy.isAvailable("C101", 1, 4, 4));
    }

    @Test
    void overlappingReservationIsRejected() {
        occupancy.reserve("C101", 1, 2, 3);

        assertThrows(IllegalStateException.class,
                () -> occupancy.reserve("C101", 1, 1, 2));

        // A failed reservation must not modify free slots.
        assertTrue(occupancy.isAvailable("C101", 1, 1, 1));
        assertFalse(occupancy.isAvailable("C101", 1, 2, 3));
    }

    @Test
    void reservationsDoNotAffectOtherClassrooms() {
        occupancy.reserve("C101", 1, 1, 3);

        assertTrue(occupancy.isAvailable("C102", 1, 1, 3));
    }

    @Test
    void reservationsDoNotAffectOtherDays() {
        occupancy.reserve("C101", 1, 1, 3);

        assertTrue(occupancy.isAvailable("C101", 2, 1, 3));
    }

    @Test
    void releasedSlotsBecomeAvailable() {
        occupancy.reserve("C101", 1, 1, 2);
        occupancy.reserve("C101", 1, 4, 4);

        occupancy.release("C101", 1, 1, 2);

        assertTrue(occupancy.isAvailable("C101", 1, 1, 2));
        assertFalse(occupancy.isAvailable("C101", 1, 4, 4));
    }

    @Test
    void clearResetsAllReservations() {
        occupancy.reserve("C101", 1, 1, 4);
        occupancy.reserve("C102", 3, 2, 4);

        occupancy.clear();

        for (int day = 1; day <= 3; day++) {
            assertTrue(occupancy.isAvailable("C101", day, 1, 4));
            assertTrue(occupancy.isAvailable("C102", day, 1, 4));
        }
    }

    @Test
    void invalidTimeRangesAreRejected() {
        assertFalse(occupancy.isAvailable("C101", 0, 1, 2));
        assertFalse(occupancy.isAvailable("C101", 4, 1, 2));
        assertFalse(occupancy.isAvailable("C101", 1, 0, 2));
        assertFalse(occupancy.isAvailable("C101", 1, 1, 5));
        assertFalse(occupancy.isAvailable("C101", 1, 3, 2));
    }

    @Test
    void unknownClassroomIsNotAvailable() {
        assertFalse(occupancy.isAvailable("UNKNOWN", 1, 1, 2));
    }

    @Test
    void invalidReservationIsRejected() {
        assertThrows(IllegalStateException.class,
                () -> occupancy.reserve("UNKNOWN", 1, 1, 2));

        assertThrows(IllegalStateException.class,
                () -> occupancy.reserve("C101", 1, 1, 5));
    }

    @Test
    void invalidReleaseIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> occupancy.release("UNKNOWN", 1, 1, 2));

        assertThrows(IllegalArgumentException.class,
                () -> occupancy.release("C101", 1, 1, 5));
    }

    @Test
    void invalidOccupancyDimensionsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ClassroomOccupancy(
                        List.of(room1), 0, 4));

        assertThrows(IllegalArgumentException.class,
                () -> new ClassroomOccupancy(
                        List.of(room1), 3, 0));
    }
}
package com.examscheduler.allocation;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Student;
import com.examscheduler.model.Course;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for classroom selection, combination generation
 * and reservation operations.
 *
 * @author Şilan Atçı
 * @version 1.0
 */
class ClassroomAllocatorTest {

    private Classroom classroom1;
    private Classroom classroom2;
    private Classroom classroom3;

    private ClassroomOccupancy occupancy;
    private ClassroomAllocator allocator;

    @BeforeEach
    void setUp() {
        classroom1 = new Classroom("C101", 20);
        classroom2 = new Classroom("C102", 30);
        classroom3 = new Classroom("C103", 70);

        List<Classroom> classrooms = List.of(
                classroom1, classroom2, classroom3
        );

        occupancy = new ClassroomOccupancy(classrooms, 3, 5);
        allocator = new ClassroomAllocator(classrooms, occupancy);
    }
    /**
     * Creates a course with the specified number of students.
     *
     * @param courseCode the course code
     * @param studentCount the number of registered students
     * @return the course with its registered students
     */
    private Course createCourse(String courseCode, int studentCount) {

        Course course = new Course(courseCode, 60);

        for (int i = 1; i <= studentCount; i++) {
            course.addStudent(
                    new Student(String.format("STD%03d", i)));
        }

        return course;
    }

    /**
     * Collects lazily generated combinations for unit testing.
     */
    private List<List<Classroom>> collectCombinations(
            Iterable<List<Classroom>> combinations) {

        List<List<Classroom>> result = new ArrayList<>();

        for (List<Classroom> combination : combinations) {
            result.add(combination);
        }

        return result;
    }

    // Classroom availability tests

    @Test
    void allClassroomsAreInitiallyAvailable() {
        List<Classroom> available =
                allocator.findAvailableClassrooms(1, 1, 1);

        assertEquals(3, available.size());
        assertTrue(available.contains(classroom1));
        assertTrue(available.contains(classroom2));
        assertTrue(available.contains(classroom3));
    }

    @Test
    void reservedClassroomIsExcluded() {
        occupancy.reserve("C101", 1, 1, 1);

        List<Classroom> available =
                allocator.findAvailableClassrooms(1, 1, 1);

        assertEquals(2, available.size());
        assertFalse(available.contains(classroom1));
    }

    @Test
    void classroomMustBeAvailableThroughoutExam() {
        occupancy.reserve("C102", 1, 2, 2);

        List<Classroom> available =
                allocator.findAvailableClassrooms(1, 1, 3);

        assertEquals(2, available.size());
        assertFalse(available.contains(classroom2));
    }

    // Greedy classroom allocation tests

    @Test
    void smallestSuitableClassroomIsSelected() {
        Course course = createCourse("CE101", 15);
        Optional<List<Classroom>> result =
                allocator.allocateClassrooms(course, 1, 1, 1);

        assertTrue(result.isPresent());
        assertEquals(1, result.get().size());
        assertSame(classroom1, result.get().get(0));
    }

    @Test
    void multipleClassroomsAreSelectedWhenRequired() {
        Course course = createCourse("CE101", 100);

        Optional<List<Classroom>> result =
                allocator.allocateClassrooms(course, 1, 1, 1);

        assertTrue(result.isPresent());
        assertEquals(2, result.get().size());
        assertTrue(result.get().contains(classroom2));
        assertTrue(result.get().contains(classroom3));
    }

    @Test
    void insufficientCapacityReturnsEmptyOptional() {
        Course course = createCourse("CE101", 130);

        Optional<List<Classroom>> result =
                allocator.allocateClassrooms(course, 1, 1, 1);

        assertTrue(result.isEmpty());
    }

    @Test
    void allocationDoesNotReserveClassrooms() {
        Course course = createCourse("CE101", 100);

        allocator.allocateClassrooms(course, 1, 1, 2);

        assertTrue(occupancy.isAvailable("C101", 1, 1, 2));
        assertTrue(occupancy.isAvailable("C102", 1, 1, 2));
        assertTrue(occupancy.isAvailable("C103", 1, 1, 2));
    }

    // Classroom combination tests

    @Test
    void allNecessaryCombinationsAreGenerated() {
        Course course = createCourse("CE101", 45);

        List<List<Classroom>> combinations =
                collectCombinations(
                        allocator.findFeasibleCombinations(course, 1, 1, 1)
                );
        assertEquals(2, combinations.size());

        assertTrue(combinations.stream().anyMatch(
                combination -> combination.size() == 2
                        && combination.contains(classroom1)
                        && combination.contains(classroom2)
        ));

        assertTrue(combinations.stream().anyMatch(
                combination -> combination.size() == 1
                        && combination.contains(classroom3)
        ));
    }

    @Test
    void redundantClassroomsAreExcludedFromCombinations() {
        Course course = createCourse("CE101", 15);

        List<List<Classroom>> combinations =
                collectCombinations(allocator.findFeasibleCombinations(course, 1, 1, 1));

        assertEquals(3, combinations.size());

        for (List<Classroom> combination : combinations) {
            assertEquals(1, combination.size());
        }
    }

    @Test
    void unavailableClassroomsAreExcludedFromCombinations() {
        Course course = createCourse("CE101", 45);

        occupancy.reserve("C103", 1, 1, 1);

        List<List<Classroom>> combinations =
                collectCombinations(allocator.findFeasibleCombinations(course, 1, 1, 1));

        assertEquals(1, combinations.size());
        assertEquals(2, combinations.get(0).size());
        assertTrue(combinations.get(0).contains(classroom1));
        assertTrue(combinations.get(0).contains(classroom2));
        assertFalse(combinations.get(0).contains(classroom3));
    }

    @Test
    void insufficientCapacityReturnsEmptyCombinationList() {
        Course course = createCourse("CE101", 130);

        List<List<Classroom>> combinations =
                collectCombinations(allocator.findFeasibleCombinations(course, 1, 1, 1));

        assertTrue(combinations.isEmpty());
    }

    @Test
    void combinationSearchDoesNotReserveClassrooms() {
        Course course = createCourse("CE101", 45);

        collectCombinations(allocator.findFeasibleCombinations(course, 1, 1, 2));

        assertTrue(occupancy.isAvailable("C101", 1, 1, 2));
        assertTrue(occupancy.isAvailable("C102", 1, 1, 2));
        assertTrue(occupancy.isAvailable("C103", 1, 1, 2));
    }

    @Test
    void alternativeCombinationAllowsBothExamsToFit() {
        Course courseA = createCourse("CE101", 15);
        Course courseB = createCourse("CE102", 100);

        // An unsuitable classroom choice blocks the second exam.
        allocator.reserveClassrooms(List.of(classroom3), 1, 1, 1);

        assertTrue(
                allocator.allocateClassrooms(courseB, 1, 1, 1)
                        .isEmpty()
        );

        // Undo the unsuitable classroom selection.
        allocator.releaseClassrooms(List.of(classroom3), 1, 1, 1);

        Iterable<List<Classroom>> alternatives =
                allocator.findFeasibleCombinations(courseA, 1, 1, 1);

        boolean bothExamsFit = false;

        // Try alternative classroom combinations.
        for (List<Classroom> combination : alternatives) {

            allocator.reserveClassrooms(combination, 1, 1, 1);

            Optional<List<Classroom>> secondAllocation =
                    allocator.allocateClassrooms(courseB, 1, 1, 1);

            if (secondAllocation.isPresent()) {
                allocator.reserveClassrooms(
                        secondAllocation.get(), 1, 1, 1
                );

                bothExamsFit = true;
                break;
            }

            allocator.releaseClassrooms(combination, 1, 1, 1);
        }

        assertTrue(bothExamsFit);
    }

    // Reservation and release tests

    @Test
    void multipleClassroomsCanBeReserved() {
        allocator.reserveClassrooms(
                List.of(classroom1, classroom2), 1, 1, 3
        );

        assertFalse(occupancy.isAvailable("C101", 1, 1, 3));
        assertFalse(occupancy.isAvailable("C102", 1, 1, 3));
        assertTrue(occupancy.isAvailable("C103", 1, 1, 3));
    }

    @Test
    void reservedClassroomsCanBeReleased() {
        List<Classroom> selected =
                List.of(classroom1, classroom2);

        allocator.reserveClassrooms(selected, 1, 1, 3);
        allocator.releaseClassrooms(selected, 1, 1, 3);

        assertTrue(occupancy.isAvailable("C101", 1, 1, 3));
        assertTrue(occupancy.isAvailable("C102", 1, 1, 3));
    }

    @Test
    void failedReservationDoesNotAffectOtherClassrooms() {
        occupancy.reserve("C102", 1, 1, 1);

        assertThrows(
                IllegalStateException.class,
                () -> allocator.reserveClassrooms(
                        List.of(classroom1, classroom2), 1, 1, 1
                )
        );

        assertTrue(occupancy.isAvailable("C101", 1, 1, 1));
        assertFalse(occupancy.isAvailable("C102", 1, 1, 1));
    }

    @Test
    void duplicateClassroomReservationIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> allocator.reserveClassrooms(
                        List.of(classroom1, classroom1), 1, 1, 1
                )
        );

        assertTrue(occupancy.isAvailable("C101", 1, 1, 1));
    }

    @Test
    void expiredDeadlineReturnsEmptyCombinationList() {
        Course course = createCourse("CE101", 45);

        long deadline = System.nanoTime() - TimeUnit.SECONDS.toNanos(1);

        List<List<Classroom>> combinations =
                collectCombinations(allocator.findFeasibleCombinations(
                        course, 1, 1, 1, deadline));

        assertTrue(combinations.isEmpty());
    }

    @Test
    void validDeadlineReturnsFeasibleCombinations() {
        Course course = createCourse("CE101", 45);

        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(25);

        List<List<Classroom>> expected =
                collectCombinations(allocator.findFeasibleCombinations(course, 1, 1, 1));

        List<List<Classroom>> actual =
                collectCombinations(allocator.findFeasibleCombinations(
                        course, 1, 1, 1, deadline));

        assertEquals(expected, actual);
    }

    @Test
    void expiredDeadlineDoesNotModifyOccupancy() {
        Course course = createCourse("CE101", 45);

        long deadline = System.nanoTime() - TimeUnit.SECONDS.toNanos(1);

        collectCombinations(allocator.findFeasibleCombinations(
                course, 1, 1, 2, deadline));

        assertTrue(occupancy.isAvailable("C101", 1, 1, 2));
        assertTrue(occupancy.isAvailable("C102", 1, 1, 2));
        assertTrue(occupancy.isAvailable("C103", 1, 1, 2));
    }
    @Test
    void singleRoomCombinationIsGeneratedFirst() {
        Course course = createCourse("CE101", 45);
        Iterator<List<Classroom>> iterator =
                allocator.findFeasibleCombinations(course, 1, 1, 1).iterator();

        assertTrue(iterator.hasNext());
        assertEquals(List.of(classroom3), iterator.next());
    }

    @Test
    void largeCombinationSearchGeneratesFirstResultQuickly() {
        List<Classroom> classrooms = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            classrooms.add(new Classroom("ROOM" + i, 10));
        }

        ClassroomOccupancy largeOccupancy =
                new ClassroomOccupancy(classrooms, 3, 5);
        ClassroomAllocator largeAllocator =
                new ClassroomAllocator(classrooms, largeOccupancy);
        Course course = createCourse("CE101", 100);

        assertTimeoutPreemptively(java.time.Duration.ofSeconds(2), () -> {
            Iterator<List<Classroom>> iterator = largeAllocator
                    .findFeasibleCombinations(course, 1, 1, 1).iterator();
            assertTrue(iterator.hasNext());
            List<Classroom> first = iterator.next();
            assertEquals(10, first.size());
            assertEquals(100, first.stream().mapToInt(Classroom::getCapacity).sum());
        });
    }

    @Test
    void interruptedThreadStopsCombinationGeneration() {
        Course course = createCourse("CE101", 45);
        Iterator<List<Classroom>> iterator =
                allocator.findFeasibleCombinations(course, 1, 1, 1).iterator();

        Thread.currentThread().interrupt();
        try {
            assertFalse(iterator.hasNext());
        } finally {
            Thread.interrupted();
        }
    }
}

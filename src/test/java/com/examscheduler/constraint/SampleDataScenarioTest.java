package com.examscheduler.constraint;

import com.examscheduler.data.DataImportService;
import com.examscheduler.data.ImportResult;
import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.scheduling.ExamScheduler;
import com.examscheduler.scheduling.SchedulingConfig;
import com.examscheduler.scheduling.SchedulingResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Shared end-to-end scenarios on the instructor's sample data (samples/ folder):
 * 20 courses x 40 students, 10 classrooms x 40 seats, default 90-minute exams.
 * Every pair of courses shares students, so the minimum number of days is known exactly.
 */
public class SampleDataScenarioTest {

    private static List<Course> courses;
    private static List<Classroom> classrooms;

    @BeforeAll
    static void importSamples() {
        DataImportService service = new DataImportService();
        ImportResult<Classroom> rooms = service.importClassrooms(new File("samples/classrooms.csv"));
        ImportResult<Course> registered = service.importCoursesAndRegistrations(
                new File("samples/courses.csv"), new File("samples/attendance.csv"));
        assertTrue(rooms.isSuccessful(), rooms.getErrorSummary());
        assertTrue(registered.isSuccessful(), registered.getErrorSummary());
        courses = service.getRepository().getCourses();
        classrooms = service.getRepository().getClassrooms();
    }

    @Test
    void sampleFilesImportCompletely() {
        assertEquals(20, courses.size());
        assertEquals(10, classrooms.size());
        assertEquals(800, courses.stream().mapToInt(Course::getStudentCount).sum());
    }

    @Test
    void tooFewDaysAreRejectedWithTheExactMinimum() {
        // 90-min exams need 2 of the 60-min slots; 2 + gap + 2 > 4, so one course per day -> 20 days
        assertMinimumDays(20, 4, 60);
        // 5 slots: two exams per day (slots 1-2 and 4-5) -> 10 days
        assertMinimumDays(10, 5, 60);
        // 90-min slots: one slot per exam, 1 + gap + 1 fits in 4 -> 10 days
        assertMinimumDays(10, 4, 90);
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void schedulerProducesAValidScheduleAtTheMinimum() {
        for (int[] c : new int[][]{{20, 4, 60}, {10, 5, 60}, {10, 4, 90}}) {
            SchedulingResult result = new ExamScheduler()
                    .generateSchedule(courses, classrooms, new SchedulingConfig(c[0], c[1], c[2]));
            assertTrue(result.isSuccess(), result.getMessage());
            assertEquals(20, result.getScheduledExams().size());
            ValidationReport report = new ScheduleValidator(c[2], c[1]).validateSchedule(result.getScheduledExams());
            assertTrue(report.isValid(), report.toString());
        }
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void schedulerAnswersQuicklyWhenOneDayShort() {
        // Before the clash-group rule this case made backtracking run for a very long time.
        SchedulingResult result = new ExamScheduler()
                .generateSchedule(courses, classrooms, new SchedulingConfig(19, 4, 60));
        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("at least 20"), result.getMessage());
    }

    private static void assertMinimumDays(int minimumDays, int slotsPerDay, int slotMinutes) {
        FeasibilityReport tooFew = new FeasibilityChecker(minimumDays - 1, slotsPerDay, slotMinutes)
                .check(courses, classrooms);
        assertFalse(tooFew.isFeasible(), "expected " + (minimumDays - 1) + " days to be rejected");
        assertEquals(minimumDays, tooFew.getSuggestedMinimumDays());
        assertTrue(new FeasibilityChecker(minimumDays, slotsPerDay, slotMinutes)
                .check(courses, classrooms).isFeasible(), "expected " + minimumDays + " days to pass");
    }
}

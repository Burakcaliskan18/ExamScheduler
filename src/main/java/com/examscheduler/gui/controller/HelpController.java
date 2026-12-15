package com.examscheduler.gui.controller;

import com.examscheduler.gui.DialogManager;

public class HelpController {

    private final DialogManager dialogManager =
            new DialogManager();

    public void initialize() {
    }

    // General application workflow

    public void showUserGuide() {

        dialogManager.showInformation(
                "User Guide",
                """
                Follow these steps to create an exam schedule:

                1. Open the Import Data screen.
                2. Select the required CSV files.
                3. Add optional input files if available.
                4. Click Import Data.
                5. Configure and save the exam period.
                6. Generate the exam schedule.
                7. View and filter the generated results.

                If the input data changes, use Reimport Data
                and generate a new schedule.
                """
        );
    }

    // CSV import instructions

    public void showImportInstructions() {

        dialogManager.showInformation(
                "Import Instructions",
                """
                REQUIRED FILES

                - Course Registrations:
                  Course codes and registered students.

                - Classroom Capacities:
                  Classroom IDs and seating capacities.

                OPTIONAL FILES

                - Course List:
                  Additional course definitions.

                - Student List:
                  Student IDs for registration validation.

                DATA MANAGEMENT

                Import Data:
                Loads the selected CSV files.

                Reimport Data:
                Replaces existing data after successful validation
                and clears the previously generated schedule.

                Remove:
                Removes an optional file from the selection.

                Clear Selection:
                Clears file selections without deleting
                previously imported data.

                Clear Imported Data:
                Removes imported data and the generated schedule.

                If an import fails during file validation,
                previously imported data is preserved.
                """
        );
    }

    // Exam configuration instructions

    public void showConfigurationInstructions() {

        dialogManager.showInformation(
                "Configuration Instructions",
                """
                Complete the following configuration fields:

                - Exam Start Date
                - Number of Exam Days
                - Number of Slots per Day
                - Slot Duration in Minutes
                - Daily Start Time (HH:mm)

                All numerical values must be positive.

                The configured daily time slots must fit
                within a single calendar day.

                Click Save Configuration to apply the settings.

                Reset Configuration clears the saved settings.

                Changing or resetting the saved configuration
                invalidates any previously generated schedule.

                Imported course and classroom data is preserved.
                """
        );
    }

    // Schedule generation and viewing instructions

    public void showSchedulingInstructions() {

        dialogManager.showInformation(
                "Scheduling Instructions",
                """
                Before generating an exam schedule:

                1. Successfully import the required CSV data.
                2. Complete and save the exam configuration.
                3. Check the Input Readiness section.

                Once scheduling is available, use Generate Schedule
                to create a schedule.

                Use Regenerate to generate a new schedule.

                Use Clear Schedule to remove the generated schedule
                without deleting imported data or configuration.

                VIEWING RESULTS

                The View Schedule screen supports the following
                filter types:

                - Student ID
                - Course Code
                - Classroom ID
                - Exam Day

                Search and schedule display functions require
                a generated schedule and an available query module.
                """
        );
    }

    // Mandatory scheduling constraints

    public void showConstraintInformation() {

        dialogManager.showInformation(
                "Scheduling Constraints",
                """
                The following constraints must be satisfied:

                1. No Overlapping Exams

                   A student cannot attend more than one
                   exam at the same time.

                2. No Consecutive Exam Slots

                   At least one free time slot must exist
                   between a student's exams on the same day.

                3. Maximum Two Exams per Day

                   A student cannot have more than
                   two exams on the same day.

                4. Classroom Capacity

                   The number of assigned students must not
                   exceed the available classroom capacity.

                Mandatory constraints cannot be disabled
                to obtain a schedule.

                If no valid schedule can be generated,
                consider increasing the available exam days
                or time slots.
                """
        );
    }

    // Common problems and solutions

    public void showTroubleshooting() {

        dialogManager.showInformation(
                "Troubleshooting",
                """
                IMPORT BUTTON IS DISABLED

                Make sure both required CSV files are selected
                and all selected files are accessible.

                IMPORT FAILED

                Check the CSV format, course codes, student IDs
                and classroom capacities.

                Correct the source files and try again.

                CONFIGURATION COULD NOT BE SAVED

                Check that all required fields are completed,
                numerical values are positive and the daily
                time range is valid.

                GENERATE BUTTON IS DISABLED

                Check whether the required data has been imported
                and the exam configuration has been saved.

                Schedule generation also requires an available
                scheduling module.

                NO VALID SCHEDULE FOUND

                Consider increasing the number of exam days
                or available time slots.

                SEARCH BUTTON IS DISABLED

                A generated schedule, an available query module,
                a filter type and a search value are required.

                Mandatory constraints must remain satisfied.
                """
        );
    }

    // Application information

    public void showAboutApplication() {

        dialogManager.showInformation(
                "About ExamScheduler",
                """
                ExamScheduler

                SE302 - Software Engineering Project

                A desktop application designed to assist
                Student Affairs with exam scheduling.

                Main Features:

                - CSV-based data import and reimport
                - Configurable exam periods and time slots
                - Constraint-based exam scheduling
                - Classroom allocation
                - Student, course, classroom and day-based views

                Developed using Java, JavaFX and Maven.
                """
        );
    }
}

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

        dialogManager.showScrollableInformation(
                "Import Instructions",
                """
                REQUIRED CSV FILES
    
                1. Course Registrations (attendance.csv)
    
                Write each course code on a separate line,
                followed by its registered student IDs in
                square brackets, separated by commas.
    
                Example:
    
                CourseCode_01
                ['Std_ID_170', 'Std_ID_077']
    
                CourseCode_02
                ['Std_ID_097', 'Std_ID_202']
    
    
                2. Classroom Capacities (classrooms.csv)
    
                Write one classroom per line.
                Separate the classroom ID and its seating
                capacity using a semicolon (;).
    
                Example:
    
                ALL OF THE CLASSROOMS; AND THEIR CAPACITIES IN THE SYSTEM
                Classroom_01;40
                Classroom_02;40
    
    
                OPTIONAL CSV FILES
    
                3. Course List (courses.csv)
    
                Write one course code per line.
    
                Example:
    
                ALL OF THE COURSES IN THE SYSTEM
                CourseCode_01
                CourseCode_02
    
    
                4. Student List (students.csv)
    
                Write one student ID per line.
    
                Example:
    
                ALL OF THE STUDENTS IN THE SYSTEM
                Std_ID_170
                Std_ID_077
                Std_ID_097
                Std_ID_202
    
    
                FILE FORMAT GUIDELINES
    
                - Save all input files with the .csv extension.
                - Follow the structure shown in the examples.
                - Use consistent course codes and student IDs
                  across all files.
                - Classroom capacities must be positive integers.
                - Both required files must be selected.
                - Course List and Student List are optional.
    
    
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
                       
                If a schedule exists, the application asks
                for confirmation before clearing it.
                        
                Click OK to continue or Cancel to keep
                the current schedule and saved configuration.

                Imported course and classroom data is preserved.
                """
        );
    }

    // Schedule generation and viewing instructions
    public void showSchedulingInstructions() {

        dialogManager.showScrollableInformation(
                "Scheduling Instructions",
                """
                Before generating an exam schedule:
    
                1. Successfully import the required CSV data.
                2. Complete and save the exam configuration.
                3. Check the Input Readiness section.
                4. Click Generate Schedule.
    
                The application checks input feasibility and
                searches for a schedule using Greedy and,
                when necessary, Backtracking algorithms.
    
                Classroom allocation, student assignments
                and mandatory constraint validation are
                performed during schedule generation.
   
                To generate a new schedule using the same
                configuration, clear the current schedule
                and click Generate Schedule again.
                       
                To use different settings, update and save
                the exam configuration before generating
                a new schedule.
    
                Use Clear Schedule to remove the generated
                schedule without deleting imported data
                or configuration.
    
                VIEWING RESULTS
    
                Open View Schedule to display the generated
                exam schedule.
    
                Available filters:
    
                - Student ID
                - Course Code
                - Classroom ID
                - Exam Day
    
                Select a filter, enter a value and click Search.
    
                Show All:
                Displays the full exam schedule.
    
                Refresh:
                Reloads results using the current filter
                and search value.
    
                Reset Filters:
                Clears filters and displays the full schedule.
    
                Clear Results:
                Clears displayed results without deleting
                the generated schedule.
    
                Search and display functions require a
                generated schedule and saved configuration.
                
                CANCELLING GENERATION
                        
                Click Cancel while schedule generation is running
                to request cancellation.
                        
                Wait until the scheduling process stops safely
                before starting another operation.
                        
                If generation is cancelled or unsuccessful,
                you can try again using Generate Schedule.       
                        
                        
                GENERATION RESULTS
                        
                Generation Successful:
                A valid exam schedule has been generated.
                        
                Generation Timed Out:
                The scheduling process exceeded its time limit.
                A valid solution may still exist.
                        
                No Valid Schedule Found:
                No valid schedule was found under the current
                configuration and mandatory constraints.
                        
                Generation Cancelled:
                The scheduling process was cancelled.
                       
                Courses without registered students are excluded
                from the generated exam schedule.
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

        dialogManager.showScrollableInformation(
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
    
                Check whether the required data has been
                imported and the configuration has been saved.
    
                If a schedule already exists, use Clear
                Schedule or change and save the exam
                configuration to enable Generate Schedule.
    
                GENERATION IN PROGRESS
    
                Wait until the scheduling process is complete.
    
                Navigation and input changes are temporarily
                disabled during generation.
    
                NO VALID SCHEDULE FOUND
    
                Review the generation error message.
    
                Consider increasing the number of exam days,
                available time slots or classroom resources.
    
                Mandatory constraints must remain satisfied.
    
                SEARCH BUTTON IS DISABLED
    
                Make sure a schedule has been generated,
                configuration is available, a filter type
                is selected and a search value is entered.
    
                NO RESULTS FOUND
    
                Check the entered student ID, course code,
                classroom ID or exam day.
    
                Use Show All to inspect the complete schedule.
    
                SCHEDULE IS NO LONGER AVAILABLE
    
                Successfully reimporting data or changing
                the saved configuration invalidates the
                previously generated schedule.
    
                Generate a new schedule using the updated inputs.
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

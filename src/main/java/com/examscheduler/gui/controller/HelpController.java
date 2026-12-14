package com.examscheduler.gui.controller;

import com.examscheduler.gui.DialogManager;

public class HelpController {

    private final DialogManager dialogManager =
            new DialogManager();

    public void initialize() {
    }

    public void showUserGuide() {
        dialogManager.showInformation(
                "User Guide",
                """
                1. Import the course and classroom files.
                2. Configure the exam period.
                3. Generate the exam schedule.
                4. View the generated schedule.
                """
        );
    }

    public void showImportInstructions() {
        dialogManager.showInformation(
                "Import Instructions",
                """
                Select the course registration file
                and the classroom capacity file.

                If the source data changes, update
                the files and import them again.
                """
        );
    }

    public void showConfigurationInstructions() {
        dialogManager.showInformation(
                "Configuration Instructions",
                """
                Specify the exam period and available
                time slots before generating a schedule.
                """
        );
    }

    public void showSchedulingInstructions() {
        dialogManager.showInformation(
                "Scheduling Instructions",
                """
                Import the required files and complete
                the exam period configuration.

                Generate the schedule and view the
                results using the available filters.
                """
        );
    }

    public void showConstraintInformation() {
        dialogManager.showInformation(
                "Scheduling Constraints",
                """
                A student cannot have overlapping exams.

                A student cannot have exams in
                consecutive time slots.

                A student cannot have more than
                two exams on the same day.
                """
        );
    }

    public void showTroubleshooting() {
        dialogManager.showInformation(
                "Troubleshooting",
                """
                Check the imported files and configuration.

                If a valid schedule cannot be generated,
                consider increasing the number of days
                or available time slots.

                Mandatory student constraints cannot
                be disabled.
                """
        );
    }

    public void showAboutApplication() {
        dialogManager.showInformation(
                "About ExamScheduler",
                """
                ExamScheduler
                SE302 Software Engineering Project

                A desktop application designed to assist
                Student Affairs with exam scheduling.
                """
        );
    }
}
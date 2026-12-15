package com.examscheduler.gui.controller;

import com.examscheduler.data.DataRepository;
import com.examscheduler.gui.ApplicationState;
import com.examscheduler.gui.DialogManager;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;

public class ScheduleController {

    // Input readiness components

    @FXML
    private Label courseDataStatusLabel;

    @FXML
    private Label classroomDataStatusLabel;

    @FXML
    private Label configurationStatusLabel;

    // Generation status components

    @FXML
    private Label generationStatusLabel;

    @FXML
    private Label progressLabel;

    @FXML
    private ProgressBar generationProgressBar;

    @FXML
    private TextArea generationResultArea;

    // Schedule action buttons

    @FXML
    private Button generateButton;

    @FXML
    private Button regenerateButton;

    @FXML
    private Button clearScheduleButton;

    // Shared application state

    private final ApplicationState applicationState =
            ApplicationState.getInstance();

    private final DataRepository dataRepository =
            applicationState.getDataRepository();

    private final DialogManager dialogManager =
            new DialogManager();

    @FXML
    public void initialize() {

        resetGenerationDisplay();

        updateGenerationStatus();
    }

    // Input readiness management

    private boolean hasCourseData() {

        return !dataRepository.getCourses().isEmpty()
                && dataRepository.getCourses()
                .stream()
                .anyMatch(course ->
                        course.getStudentCount() > 0
                );
    }

    private boolean hasClassroomData() {

        return !dataRepository.getClassrooms().isEmpty();
    }

    private boolean hasRequiredInputs() {

        return dataRepository.hasRequiredData()
                && applicationState.hasConfiguration();
    }

    private void updateInputReadiness() {

        if (hasCourseData()) {

            courseDataStatusLabel.setText(
                    "Ready - "
                            + dataRepository.getCourses().size()
                            + " courses"
            );

        } else {

            courseDataStatusLabel.setText(
                    "Not imported"
            );
        }

        if (hasClassroomData()) {

            classroomDataStatusLabel.setText(
                    "Ready - "
                            + dataRepository.getClassrooms().size()
                            + " classrooms"
            );

        } else {

            classroomDataStatusLabel.setText(
                    "Not imported"
            );
        }

        configurationStatusLabel.setText(
                applicationState.hasConfiguration()
                        ? "Ready"
                        : "Not configured"
        );
    }

    // Schedule generation management

    public boolean canGenerateSchedule() {

        // Scheduling service integration is pending.
        return hasRequiredInputs()
                && isSchedulingServiceAvailable();
    }

    private boolean isSchedulingServiceAvailable() {

        // Will be updated when the scheduling
        // module is ready for integration.
        return false;
    }

    @FXML
    public void generateSchedule() {

        showGenerationUnavailable();
    }

    @FXML
    public void regenerateSchedule() {

        showGenerationUnavailable();
    }

    public void validateGeneratedSchedule() {

        // Pending schedule validation integration.
        showGenerationUnavailable();
    }

    public void displayGeneratedSchedule() {

        // Pending schedule display integration.
        showGenerationUnavailable();
    }

    // Generation error handling

    public void handleGenerationFailure() {

        handleGenerationFailure(
                "The exam schedule could not be generated."
        );
    }

    private void handleGenerationFailure(String message) {

        updateProgress(0);

        generationStatusLabel.setText(
                "Schedule generation failed."
        );

        generationResultArea.setText(message);

        updateActionButtons();

        dialogManager.showError(
                "Generation Failed",
                message
        );
    }

    private void showGenerationUnavailable() {

        if (!dataRepository.hasRequiredData()) {

            dialogManager.showWarning(
                    "Missing Input Data",
                    "Please import the required course "
                            + "registration and classroom data."
            );

        } else if (!applicationState.hasConfiguration()) {

            dialogManager.showWarning(
                    "Missing Configuration",
                    "Please complete and save "
                            + "the exam configuration."
            );

        } else {

            dialogManager.showWarning(
                    "Scheduling Unavailable",
                    "The scheduling module is not "
                            + "available yet."
            );
        }
    }

    // Schedule clearing

    @FXML
    public void clearSchedule() {

        if (!dataRepository.hasSchedule()) {
            return;
        }

        boolean confirmed =
                dialogManager.showConfirmation(
                        "Clear Schedule",
                        "Remove the generated exam schedule?"
                );

        if (confirmed) {

            dataRepository.invalidateSchedule();

            resetGenerationDisplay();

            updateGenerationStatus();
        }
    }

    // Progress management

    private void resetGenerationDisplay() {

        updateProgress(0);

        generationResultArea.clear();
    }

    private void updateProgress(double progress) {

        double normalizedProgress =
                Math.max(0, Math.min(1, progress));

        generationProgressBar.setProgress(
                normalizedProgress
        );

        progressLabel.setText(
                Math.round(normalizedProgress * 100) + "%"
        );
    }

    // Button state management

    private void updateActionButtons() {

        boolean scheduleAvailable =
                dataRepository.hasSchedule();

        generateButton.setDisable(
                !canGenerateSchedule()
                        || scheduleAvailable
        );

        regenerateButton.setDisable(
                !canGenerateSchedule()
                        || !scheduleAvailable
        );

        clearScheduleButton.setDisable(
                !scheduleAvailable
        );
    }

    // Generation status management

    public void updateGenerationStatus() {

        updateInputReadiness();

        if (!dataRepository.hasRequiredData()) {

            generationStatusLabel.setText(
                    "Waiting for required data import."
            );

        } else if (!applicationState.hasConfiguration()) {

            generationStatusLabel.setText(
                    "Waiting for exam configuration."
            );

        } else if (dataRepository.hasSchedule()) {

            generationStatusLabel.setText(
                    "An exam schedule is available."
            );

            generationResultArea.setText(
                    "Scheduled exams: "
                            + dataRepository.getSchedule().size()
            );

            updateProgress(1);

        } else if (!isSchedulingServiceAvailable()) {

            generationStatusLabel.setText(
                    "All required inputs are ready. "
                            + "Waiting for scheduling integration."
            );

        } else {

            generationStatusLabel.setText(
                    "Ready to generate the exam schedule."
            );
        }

        updateActionButtons();
    }
}

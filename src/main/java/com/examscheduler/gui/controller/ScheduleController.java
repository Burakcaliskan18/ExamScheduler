
package com.examscheduler.gui.controller;

import com.examscheduler.gui.ApplicationState;
import com.examscheduler.gui.DialogManager;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;

import java.io.File;
import java.util.Locale;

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

    private final DialogManager dialogManager =
            new DialogManager();

    @FXML
    public void initialize() {

        resetGenerationDisplay();

        updateGenerationStatus();
    }

    private boolean isValidCsvFile(File file) {

        return file != null
                && file.isFile()
                && file.canRead()
                && file.getName()
                .toLowerCase(Locale.ROOT)
                .endsWith(".csv");
    }

    private String getFileStatus(File file) {

        if (file == null) {
            return "Not selected";
        }

        if (!isValidCsvFile(file)) {
            return "File unavailable";
        }

        return "Selected - Not imported";
    }

    private void updateInputReadiness() {

        courseDataStatusLabel.setText(
                getFileStatus(
                        applicationState.getCourseFile()
                )
        );

        classroomDataStatusLabel.setText(
                getFileStatus(
                        applicationState.getClassroomFile()
                )
        );

        configurationStatusLabel.setText(
                applicationState.hasConfiguration()
                        ? "Ready"
                        : "Not configured"
        );
    }

    public boolean canGenerateSchedule() {

        // Actual scheduling requires successfully imported
        // data and an available scheduling service.
        // These dependencies are pending backend integration.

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

        // Pending scheduling result integration.
        showGenerationUnavailable();
    }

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

        dialogManager.showWarning(
                "Scheduling Unavailable",
                "Schedule generation requires imported data "
                        + "and the scheduling module."
        );
    }

    @FXML
    public void clearSchedule() {

        // Currently clears the GUI display only.
        // Shared schedule results will be cleared
        // after backend integration.

        resetGenerationDisplay();

        updateGenerationStatus();
    }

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

    private void updateActionButtons() {

        generateButton.setDisable(
                !canGenerateSchedule()
        );

        // These actions require an existing schedule.
        regenerateButton.setDisable(true);
        clearScheduleButton.setDisable(true);
    }

    public void updateGenerationStatus() {

        updateInputReadiness();

        boolean courseFileReady = isValidCsvFile(
                applicationState.getCourseFile()
        );

        boolean classroomFileReady = isValidCsvFile(
                applicationState.getClassroomFile()
        );

        boolean configurationReady =
                applicationState.hasConfiguration();

        if (!courseFileReady || !classroomFileReady) {

            generationStatusLabel.setText(
                    "Waiting for required CSV files."
            );

        } else if (!configurationReady) {

            generationStatusLabel.setText(
                    "Waiting for exam configuration."
            );

        } else {

            generationStatusLabel.setText(
                    "CSV files selected and configuration saved. "
                            + "Waiting for data import and scheduling integration."
            );
        }

        updateActionButtons();
    }
}

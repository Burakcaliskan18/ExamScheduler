package com.examscheduler.gui.controller;

import com.examscheduler.data.DataRepository;
import com.examscheduler.gui.ApplicationState;
import com.examscheduler.gui.DialogManager;

import com.examscheduler.model.Course;
import com.examscheduler.model.Classroom;
import com.examscheduler.scheduling.ExamScheduler;
import com.examscheduler.scheduling.SchedulingConfig;
import com.examscheduler.scheduling.SchedulingResult;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;

import java.util.List;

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

    // Scheduling service

    private final ExamScheduler examScheduler =
            new ExamScheduler();

    private boolean generationInProgress = false;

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

        return hasRequiredInputs()
                && !generationInProgress;
    }

    @FXML
    public void generateSchedule() {

        if (!canGenerateSchedule()) {

            showGenerationUnavailable();

            return;
        }

        if (dataRepository.hasSchedule()) {

            return;
        }

        startScheduleGeneration();
    }

    @FXML
    public void regenerateSchedule() {

        if (!canGenerateSchedule()) {

            showGenerationUnavailable();

            return;
        }

        if (!dataRepository.hasSchedule()) {

            return;
        }

        boolean confirmed =
                dialogManager.showConfirmation(
                        "Regenerate Schedule",
                        "Generate a new exam schedule?\n"
                                + "The existing schedule will be "
                                + "replaced only if generation "
                                + "is successful."
                );

        if (confirmed) {

            startScheduleGeneration();
        }
    }

    // Background scheduling execution

    private void startScheduleGeneration() {

        List<Course> courses =
                List.copyOf(dataRepository.getCourses());

        List<Classroom> classrooms =
                List.copyOf(dataRepository.getClassrooms());

        SchedulingConfig config =
                applicationState.getSchedulingConfig();

        Task<SchedulingResult> generationTask =
                new Task<>() {

                    @Override
                    protected SchedulingResult call() {

                        return examScheduler.generateSchedule(
                                courses,
                                classrooms,
                                config
                        );
                    }
                };

        generationTask.setOnSucceeded(event -> {

            finishGeneration();

            SchedulingResult result =
                    generationTask.getValue();

            handleGenerationResult(result);
        });

        generationTask.setOnFailed(event -> {

            finishGeneration();

            Throwable exception =
                    generationTask.getException();

            String message =
                    exception != null
                            && exception.getMessage() != null
                            ? exception.getMessage()
                            : "An unexpected scheduling error occurred.";

            handleGenerationFailure(message);
        });

        generationTask.setOnCancelled(event -> {

            finishGeneration();

            handleGenerationFailure(
                    "Schedule generation was cancelled."
            );
        });

        generationInProgress = true;

        generationStatusLabel.setText(
                "Generating exam schedule..."
        );

        generationResultArea.setText(
                "Validating inputs and searching "
                        + "for a valid exam schedule."
        );

        generationProgressBar.setProgress(
                ProgressBar.INDETERMINATE_PROGRESS
        );

        progressLabel.setText("Processing...");

        setNavigationLocked(true);

        updateActionButtons();

        Thread generationThread =
                new Thread(
                        generationTask,
                        "exam-schedule-generation"
                );

        generationThread.setDaemon(true);

        generationThread.start();
    }

    private void finishGeneration() {

        generationInProgress = false;

        setNavigationLocked(false);
    }

    // Prevent input changes during generation

    private void setNavigationLocked(boolean locked) {

        if (generateButton.getScene() == null) {

            return;
        }

        Parent root =
                generateButton.getScene().getRoot();

        root.setDisable(locked);
    }

    // Generation result management

    private void handleGenerationResult(
            SchedulingResult result) {

        if (result == null) {

            handleGenerationFailure(
                    "The scheduling service returned no result."
            );

            return;
        }

        if (!result.isSuccess()) {

            handleGenerationFailure(
                    result.getMessage()
            );

            return;
        }

        if (result.getScheduledExams().isEmpty()) {

            handleGenerationFailure(
                    "No exams were returned by "
                            + "the scheduling service."
            );

            return;
        }

        dataRepository.saveSchedule(
                result.getScheduledExams()
        );

        displayGeneratedSchedule();

        generationResultArea.setText(
                result.getMessage()
                        + "\n\n"
                        + buildScheduleSummary()
        );

        dialogManager.showInformation(
                "Generation Successful",
                result.getMessage()
                        + "\n\nScheduled exams: "
                        + result.getScheduledExams().size()
                        + "\n\nOpen View Schedule "
                        + "to inspect the results."
        );
    }

    public void displayGeneratedSchedule() {

        if (!dataRepository.hasSchedule()) {

            resetGenerationDisplay();

            updateGenerationStatus();

            return;
        }

        generationStatusLabel.setText(
                "Exam schedule generated successfully."
        );

        generationResultArea.setText(
                buildScheduleSummary()
        );

        updateProgress(1);

        updateActionButtons();
    }

    private String buildScheduleSummary() {

        return "Scheduled exams: "
                + dataRepository.getSchedule().size()
                + "\nCourses: "
                + dataRepository.getCourses().size()
                + "\nStudents in imported data: "
                + dataRepository.getStudents().size()
                + "\nAvailable classrooms: "
                + dataRepository.getClassrooms().size()
                + "\nConfigured exam days: "
                + applicationState.getSchedulingConfig()
                .getNumberOfDays()
                + "\n\nOpen View Schedule to view "
                + "and filter the generated results.";
    }

    // Generation error handling

    public void handleGenerationFailure() {

        handleGenerationFailure(
                "The exam schedule could not be generated."
        );
    }

    private void handleGenerationFailure(String message) {

        String failureMessage = message;

        if (dataRepository.hasSchedule()) {

            updateProgress(1);

            generationStatusLabel.setText(
                    "Generation failed. "
                            + "Previous schedule preserved."
            );

            failureMessage +=
                    "\n\nThe previous exam schedule "
                            + "has been preserved.";

        } else {

            updateProgress(0);

            generationStatusLabel.setText(
                    "Schedule generation failed."
            );
        }

        generationResultArea.setText(
                failureMessage
        );

        updateActionButtons();

        dialogManager.showError(
                "Generation Failed",
                failureMessage
        );
    }

    private void showGenerationUnavailable() {

        if (generationInProgress) {

            dialogManager.showWarning(
                    "Generation in Progress",
                    "Please wait until the current "
                            + "generation process is complete."
            );

        } else if (!dataRepository.hasRequiredData()) {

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
        }
    }

    // Schedule clearing

    @FXML
    public void clearSchedule() {

        if (generationInProgress
                || !dataRepository.hasSchedule()) {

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
                generationInProgress
                        || !scheduleAvailable
        );
    }

    // Generation status management

    public void updateGenerationStatus() {

        updateInputReadiness();

        if (generationInProgress) {

            generationStatusLabel.setText(
                    "Generating exam schedule..."
            );

        } else if (!dataRepository.hasRequiredData()) {

            resetGenerationDisplay();

            generationStatusLabel.setText(
                    "Waiting for required data import."
            );

        } else if (!applicationState.hasConfiguration()) {

            resetGenerationDisplay();

            generationStatusLabel.setText(
                    "Waiting for exam configuration."
            );

        } else if (dataRepository.hasSchedule()) {

            generationStatusLabel.setText(
                    "An exam schedule is available."
            );

            generationResultArea.setText(
                    buildScheduleSummary()
            );

            updateProgress(1);

        } else {

            resetGenerationDisplay();

            generationStatusLabel.setText(
                    "Ready to generate the exam schedule."
            );
        }

        updateActionButtons();
    }
}

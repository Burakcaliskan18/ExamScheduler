
package com.examscheduler.gui.controller;

import com.examscheduler.gui.ApplicationState;
import com.examscheduler.gui.DialogManager;
import com.examscheduler.scheduling.SchedulingConfig;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public class ConfigurationController {

    // FXML components
    @FXML
    private DatePicker startDatePicker;

    @FXML
    private TextField daysField;

    @FXML
    private TextField slotsField;

    @FXML
    private TextField durationField;

    @FXML
    private TextField startTimeField;

    @FXML
    private Label configurationStatusLabel;

    @FXML
    private Button saveConfigurationButton;

    @FXML
    private Button resetConfigurationButton;

    // Exam configuration values
    private LocalDate startDate;
    private int numberOfDays;
    private int slotsPerDay;
    private int slotDuration;
    private LocalTime dailyStartTime;

    // Shared application state
    private final ApplicationState applicationState =
            ApplicationState.getInstance();

    private final DialogManager dialogManager =
            new DialogManager();

    @FXML
    public void initialize() {

        saveConfigurationButton.setDisable(false);
        resetConfigurationButton.setDisable(false);

        loadConfiguration();
    }

    public void loadConfiguration() {

        if (!applicationState.hasConfiguration()) {

            clearInputFields();

            configurationStatusLabel.setText(
                    "Exam configuration has not been saved."
            );

            return;
        }

        SchedulingConfig savedConfig =
                applicationState.getSchedulingConfig();

        startDate = applicationState.getStartDate();
        dailyStartTime = applicationState.getDailyStartTime();

        numberOfDays = savedConfig.getNumberOfDays();
        slotsPerDay = savedConfig.getSlotsPerDay();
        slotDuration = savedConfig.getSlotDurationMinutes();

        // Restore saved values to the GUI
        startDatePicker.setValue(startDate);

        daysField.setText(
                String.valueOf(numberOfDays)
        );

        slotsField.setText(
                String.valueOf(slotsPerDay)
        );

        durationField.setText(
                String.valueOf(slotDuration)
        );

        startTimeField.setText(
                dailyStartTime.toString()
        );

        configurationStatusLabel.setText(
                "Saved exam configuration loaded."
        );
    }

    public void updateExamPeriod() {

        startDate = startDatePicker.getValue();

        numberOfDays = Integer.parseInt(
                daysField.getText().trim()
        );
    }

    public void updateSlotSettings() {

        slotsPerDay = Integer.parseInt(
                slotsField.getText().trim()
        );

        slotDuration = Integer.parseInt(
                durationField.getText().trim()
        );

        String timeInput = startTimeField.getText().trim();

        if (!timeInput.matches("\\d{2}:\\d{2}")) {

            throw new DateTimeParseException(
                    "Invalid time format", timeInput, 0
            );
        }

        dailyStartTime = LocalTime.parse(timeInput);
    }

    public boolean validateConfiguration() {

        if (startDate == null || dailyStartTime == null) {
            return false;
        }

        if (numberOfDays <= 0
                || slotsPerDay <= 0
                || slotDuration <= 0) {
            return false;
        }

        long totalMinutes =
                (long) slotsPerDay * slotDuration;

        long startMinutes =
                dailyStartTime.getHour() * 60L
                        + dailyStartTime.getMinute();

        return startMinutes + totalMinutes <= 1440;
    }

    @FXML
    public void saveConfiguration() {

        try {

            updateExamPeriod();
            updateSlotSettings();

            if (!validateConfiguration()) {

                updateFailureStatus(
                        "Invalid exam configuration."
                );

                dialogManager.showWarning(
                        "Invalid Configuration",
                        "Please select a valid start date, "
                                + "enter positive values for days, slots "
                                + "and slot duration, and ensure that "
                                + "daily slots do not extend beyond midnight."
                );

                return;
            }

            // Create the backend scheduling configuration
            SchedulingConfig schedulingConfig =
                    new SchedulingConfig(
                            numberOfDays,
                            slotsPerDay,
                            slotDuration
                    );
            // Ask for confirmation before invalidating
            // an existing exam schedule.
            if (applicationState.getDataRepository().hasSchedule()
                    && applicationState.isConfigurationChanged(
                    schedulingConfig,
                    startDate,
                    dailyStartTime
            )) {

                boolean confirmed =
                        dialogManager.showConfirmation(
                                "Configuration Change",
                                "Changing the configuration will clear "
                                        + "the current exam schedule.\n\n"
                                        + "You will need to generate a new "
                                        + "schedule.\n\n"
                                        + "Do you want to continue?"
                        );

                if (!confirmed) {

                    loadConfiguration();

                    return;
                }
            }

            // Save the validated configuration
            // to the shared application state
            applicationState.saveConfiguration(
                    schedulingConfig,
                    startDate,
                    dailyStartTime
            );

            configurationStatusLabel.setText(
                    "Exam configuration saved successfully."
            );

            dialogManager.showInformation(
                    "Configuration Saved",
                    buildConfigurationSummary()
            );

        } catch (NumberFormatException e) {

            updateFailureStatus(
                    "Invalid numeric input."
            );

            dialogManager.showError(
                    "Invalid Input",
                    "Number of days, slots per day and slot duration "
                            + "must be valid whole numbers."
            );

        } catch (DateTimeParseException e) {

            updateFailureStatus(
                    "Invalid daily start time."
            );

            dialogManager.showError(
                    "Invalid Time Format",
                    "Please enter a valid start time in HH:mm format."
            );

        } catch (IllegalArgumentException e) {

            updateFailureStatus(
                    "Scheduling configuration could not be saved."
            );

            dialogManager.showError(
                    "Configuration Error",
                    e.getMessage()
            );
        }
    }

    private void updateFailureStatus(String message) {

        if (applicationState.hasConfiguration()) {

            message += " Previous saved configuration retained.";
        }

        configurationStatusLabel.setText(message);
    }

    private String buildConfigurationSummary() {

        SchedulingConfig schedulingConfig =
                applicationState.getSchedulingConfig();

        long totalSlots =
                (long) schedulingConfig.getNumberOfDays()
                        * schedulingConfig.getSlotsPerDay();

        return "The exam configuration has been saved."
                + "\n\nStart Date: "
                + applicationState.getStartDate()
                + "\nNumber of Days: "
                + schedulingConfig.getNumberOfDays()
                + "\nSlots per Day: "
                + schedulingConfig.getSlotsPerDay()
                + "\nSlot Duration: "
                + schedulingConfig.getSlotDurationMinutes()
                + " minutes"
                + "\nDaily Start Time: "
                + applicationState.getDailyStartTime()
                + "\nTotal Available Slots: " + totalSlots;
    }

    public SchedulingConfig getSchedulingConfig() {

        return applicationState.getSchedulingConfig();
    }

    public LocalDate getStartDate() {

        return applicationState.getStartDate();
    }

    public LocalTime getDailyStartTime() {

        return applicationState.getDailyStartTime();
    }

    @FXML
    public void resetConfiguration() {

        // Confirm before clearing an existing schedule.
        if (applicationState.getDataRepository().hasSchedule()) {

            boolean confirmed =
                    dialogManager.showConfirmation(
                            "Reset Configuration",
                            "Resetting the configuration will clear "
                                    + "the saved settings and the "
                                    + "current exam schedule.\n\n"
                                    + "Do you want to continue?"
                    );

            if (!confirmed) {
                return;
            }
        }

        // Clear the shared saved configuration
        applicationState.clearConfiguration();

        clearInputFields();

        configurationStatusLabel.setText(
                "Exam configuration has not been saved."
        );
    }

    private void clearInputFields() {

        // Reset local configuration values
        startDate = null;
        numberOfDays = 0;
        slotsPerDay = 0;
        slotDuration = 0;
        dailyStartTime = null;

        // Clear GUI input fields
        startDatePicker.setValue(null);
        startDatePicker.getEditor().clear();

        daysField.clear();
        slotsField.clear();
        durationField.clear();
        startTimeField.clear();
    }
}

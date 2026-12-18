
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

import javafx.scene.control.Control;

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

        // Prevent invalid manual date input.
        startDatePicker.setEditable(false);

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
    // Display a field-specific validation warning
    // and focus the invalid input control.
    private void showValidationWarning(
            Control field,
            String message) {

        updateFailureStatus(message);

        dialogManager.showWarning(
                "Invalid Configuration",
                message
        );

        field.requestFocus();

        if (field instanceof TextField textField) {
            textField.selectAll();
        }
    }
    // Validate and parse a positive integer input.
    private Integer readPositiveInteger(
            TextField field,
            String fieldName) {

        String input = field.getText().trim();

        if (input.isEmpty()) {

            showValidationWarning(
                    field,
                    fieldName + " is required."
            );

            return null;
        }

        try {

            int value = Integer.parseInt(input);

            if (value <= 0) {

                showValidationWarning(
                        field,
                        fieldName + " must be greater than zero."
                );

                return null;
            }

            return value;

        } catch (NumberFormatException e) {

            showValidationWarning(
                    field,
                    fieldName + " must be a valid whole number."
            );

            return null;
        }
    }
    // Validate configuration fields individually
// before creating or saving the configuration.
    public boolean validateConfiguration() {

        // Validate the exam start date.
        try {

            startDatePicker.commitValue();

        } catch (DateTimeParseException e) {

            showValidationWarning(
                    startDatePicker,
                    "Please enter a valid start date."
            );

            return false;
        }

        startDate = startDatePicker.getValue();

        if (startDate == null) {

            showValidationWarning(
                    startDatePicker,
                    "Please select an exam start date."
            );

            return false;
        }

        // Validate the number of exam days.
        Integer validatedDays = readPositiveInteger(
                daysField,
                "Number of days"
        );

        if (validatedDays == null) {
            return false;
        }

        // Validate the number of slots per day.
        Integer validatedSlots = readPositiveInteger(
                slotsField,
                "Slots per day"
        );

        if (validatedSlots == null) {
            return false;
        }

        // Validate the duration of each slot.
        Integer validatedDuration = readPositiveInteger(
                durationField,
                "Slot duration"
        );

        if (validatedDuration == null) {
            return false;
        }

        // Validate the daily start time.
        String timeInput = startTimeField.getText().trim();

        if (timeInput.isEmpty()) {

            showValidationWarning(
                    startTimeField,
                    "Daily start time is required."
            );

            return false;
        }

        if (!timeInput.matches("\\d{2}:\\d{2}")) {

            showValidationWarning(
                    startTimeField,
                    "Daily start time must use the HH:mm format "
                            + "(e.g. 09:00)."
            );

            return false;
        }

        LocalTime validatedStartTime;

        try {

            validatedStartTime = LocalTime.parse(timeInput);

        } catch (DateTimeParseException e) {

            showValidationWarning(
                    startTimeField,
                    "Please enter a valid daily start time "
                            + "between 00:00 and 23:59."
            );

            return false;
        }

        // Ensure that daily exam slots do not
        // extend beyond midnight.
        long totalMinutes =
                (long) validatedSlots * validatedDuration;

        long startMinutes =
                validatedStartTime.getHour() * 60L
                        + validatedStartTime.getMinute();

        if (startMinutes + totalMinutes > 1440) {

            showValidationWarning(
                    slotsField,
                    "Daily exam slots cannot extend beyond midnight.\n\n"
                            + "Reduce the number of slots per day, "
                            + "shorten the slot duration, or select "
                            + "an earlier daily start time."
            );

            return false;
        }

        // Store the validated values.
        numberOfDays = validatedDays;
        slotsPerDay = validatedSlots;
        slotDuration = validatedDuration;
        dailyStartTime = validatedStartTime;

        return true;
    }

    @FXML
    public void saveConfiguration() {

        try {
            if (!validateConfiguration()) {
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

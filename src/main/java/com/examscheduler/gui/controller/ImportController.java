package com.examscheduler.gui.controller;

import com.examscheduler.gui.ApplicationState;
import com.examscheduler.gui.DialogManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.Locale;

public class ImportController {

    // FXML components
    @FXML
    private Label courseFileLabel;

    @FXML
    private Label classroomFileLabel;

    @FXML
    private Label importStatusLabel;

    // Shared application state
    private final ApplicationState applicationState =
            ApplicationState.getInstance();

    private final DialogManager dialogManager =
            new DialogManager();

    @FXML
    public void initialize() {

        updateImportStatus();
    }

    @FXML
    public void selectCourseFile() {

        File selectedFile = selectCsvFile(
                "Select Course Registration File"
        );

        if (selectedFile != null) {

            applicationState.setCourseFile(selectedFile);

            updateImportStatus();
        }
    }

    @FXML
    public void selectClassroomFile() {

        File selectedFile = selectCsvFile(
                "Select Classroom Capacity File"
        );

        if (selectedFile != null) {

            applicationState.setClassroomFile(selectedFile);

            updateImportStatus();
        }
    }

    private File selectCsvFile(String title) {

        FileChooser fileChooser = new FileChooser();

        fileChooser.setTitle(title);

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "CSV Files", "*.csv"
                )
        );

        File file = fileChooser.showOpenDialog(
                courseFileLabel.getScene().getWindow()
        );

        // Preserve the previous selection if cancelled
        if (file == null) {
            return null;
        }

        if (!isValidCsvFile(file)) {

            dialogManager.showError(
                    "Invalid File",
                    "Please select a readable CSV file."
            );

            return null;
        }

        return file;
    }

    private boolean isValidCsvFile(File file) {

        return file != null
                && file.isFile()
                && file.canRead()
                && file.getName()
                .toLowerCase(Locale.ROOT)
                .endsWith(".csv");
    }

    @FXML
    public void importCourseFile() {

        showImportUnavailable();
    }

    @FXML
    public void importClassroomFile() {

        showImportUnavailable();
    }

    @FXML
    public void reimportCourseFile() {

        showImportUnavailable();
    }

    @FXML
    public void reimportClassroomFile() {

        showImportUnavailable();
    }

    @FXML
    public void clearImportedData() {

        showImportUnavailable();
    }

    private void showImportUnavailable() {

        dialogManager.showWarning(
                "Import Unavailable",
                "The data import module is not available yet."
        );
    }

    @FXML
    public void clearFileSelection() {

        applicationState.clearFileSelection();

        updateImportStatus();
    }

    public boolean areFilesReady() {

        return isValidCsvFile(
                applicationState.getCourseFile()
        ) && isValidCsvFile(
                applicationState.getClassroomFile()
        );
    }

    public void updateImportStatus() {

        File courseFile =
                applicationState.getCourseFile();

        File classroomFile =
                applicationState.getClassroomFile();

        // Restore selected file labels
        courseFileLabel.setText(
                courseFile != null
                        ? courseFile.getName()
                        : "No file selected"
        );

        classroomFileLabel.setText(
                classroomFile != null
                        ? classroomFile.getName()
                        : "No file selected"
        );

        // Check whether selected files are still accessible
        if ((courseFile != null && !isValidCsvFile(courseFile))
                || (classroomFile != null
                && !isValidCsvFile(classroomFile))) {

            importStatusLabel.setText(
                    "A selected file is no longer accessible. "
                            + "Please select the file again."
            );

        } else if (areFilesReady()) {

            importStatusLabel.setText(
                    "Both CSV files selected. "
                            + "Data import is not available yet."
            );

        } else if (isValidCsvFile(courseFile)) {

            importStatusLabel.setText(
                    "Course file selected. "
                            + "Waiting for classroom file."
            );

        } else if (isValidCsvFile(classroomFile)) {

            importStatusLabel.setText(
                    "Classroom file selected. "
                            + "Waiting for course file."
            );

        } else {

            importStatusLabel.setText(
                    "Waiting for input files."
            );
        }
    }
}

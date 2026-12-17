
package com.examscheduler.gui.controller;

import com.examscheduler.data.ClassroomImporter;
import com.examscheduler.data.CourseImporter;
import com.examscheduler.data.DataRepository;
import com.examscheduler.data.DataValidator;
import com.examscheduler.data.EnrollmentImporter;
import com.examscheduler.data.ImportResult;
import com.examscheduler.data.StudentImporter;

import com.examscheduler.gui.ApplicationState;
import com.examscheduler.gui.DialogManager;

import com.examscheduler.model.Classroom;
import com.examscheduler.model.Course;
import com.examscheduler.model.Student;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ImportController {

    // File selection labels

    @FXML
    private Label courseFileLabel;

    @FXML
    private Label classroomFileLabel;

    @FXML
    private Label courseListFileLabel;

    @FXML
    private Label studentListFileLabel;

    // Status labels

    @FXML
    private Label importStatusLabel;

    @FXML
    private Label importedDataSummaryLabel;

    // Action buttons

    @FXML
    private Button importDataButton;

    @FXML
    private Button reimportDataButton;

    @FXML
    private Button clearDataButton;

    // Shared application state

    private final ApplicationState applicationState =
            ApplicationState.getInstance();

    private final DataRepository dataRepository =
            applicationState.getDataRepository();

    private final DialogManager dialogManager =
            new DialogManager();

    private final DataValidator dataValidator =
            new DataValidator();

    @FXML
    public void initialize() {

        updateImportStatus();
    }

    // File selection management

    @FXML
    public void selectCourseFile() {

        File file = selectCsvFile(
                "Select Course Registration File"
        );

        if (file != null) {

            applicationState.setCourseFile(file);

            updateImportStatus();
        }
    }

    @FXML
    public void selectClassroomFile() {

        File file = selectCsvFile(
                "Select Classroom Capacity File"
        );

        if (file != null) {

            applicationState.setClassroomFile(file);

            updateImportStatus();
        }
    }

    @FXML
    public void selectCourseListFile() {

        File file = selectCsvFile(
                "Select Course List File"
        );

        if (file != null) {

            applicationState.setCourseListFile(file);

            updateImportStatus();
        }
    }

    @FXML
    public void selectStudentListFile() {

        File file = selectCsvFile(
                "Select Student List File"
        );

        if (file != null) {

            applicationState.setStudentListFile(file);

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

        if (file == null) {
            return null;
        }

        if (!isValidCsvFile(file)) {

            dialogManager.showWarning(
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

    private boolean isOptionalFileValid(File file) {

        return file == null || isValidCsvFile(file);
    }

    public boolean areFilesReady() {

        return isValidCsvFile(
                applicationState.getCourseFile()
        ) && isValidCsvFile(
                applicationState.getClassroomFile()
        ) && isOptionalFileValid(
                applicationState.getCourseListFile()
        ) && isOptionalFileValid(
                applicationState.getStudentListFile()
        );
    }

    // Import operations

    @FXML
    public void importData() {

        if (!dataRepository.isEmpty()) {

            dialogManager.showWarning(
                    "Data Already Imported",
                    "Please use Reimport Data to replace "
                            + "the existing data."
            );

            return;
        }

        performImport();
    }

    @FXML
    public void reimportData() {

        if (!areFilesReady()) {

            showMissingFilesWarning();

            return;
        }

        boolean confirmed =
                dialogManager.showConfirmation(
                        "Reimport Data",
                        "Replace the previously imported data? "
                                + "Any generated schedule will "
                                + "be cleared after a successful import."
                );

        if (confirmed) {

            performImport();
        }
    }

    private void performImport() {

        if (!areFilesReady()) {

            showMissingFilesWarning();

            return;
        }

        try {

            List<Course> courses = new ArrayList<>();

            List<Student> students = new ArrayList<>();

            // Step 1: Import optional course list

            File courseListFile =
                    applicationState.getCourseListFile();

            if (courseListFile != null) {

                CourseImporter courseImporter =
                        new CourseImporter(dataValidator);

                ImportResult<Course> courseResult =
                        courseImporter.importFile(courseListFile);

                if (!courseResult.isSuccessful()) {

                    handleImportFailure(
                            "Course List",
                            courseResult.getErrorSummary()
                    );

                    return;
                }

                courses = new ArrayList<>(
                        courseResult.getItems()
                );
            }

            // Step 2: Import optional student list

            File studentListFile =
                    applicationState.getStudentListFile();

            if (studentListFile != null) {

                StudentImporter studentImporter =
                        new StudentImporter(dataValidator);

                ImportResult<Student> studentResult =
                        studentImporter.importFile(studentListFile);

                if (!studentResult.isSuccessful()) {

                    handleImportFailure(
                            "Student List",
                            studentResult.getErrorSummary()
                    );

                    return;
                }

                students = new ArrayList<>(
                        studentResult.getItems()
                );
            }

            // Step 3: Import course registrations

            EnrollmentImporter enrollmentImporter =
                    new EnrollmentImporter(
                            dataValidator,
                            courses,
                            students
                    );

            ImportResult<Course> enrollmentResult =
                    enrollmentImporter.importFile(
                            applicationState.getCourseFile()
                    );

            if (!enrollmentResult.isSuccessful()) {

                handleImportFailure(
                        "Course Registrations",
                        enrollmentResult.getErrorSummary()
                );

                return;
            }

            courses = new ArrayList<>(
                    enrollmentResult.getItems()
            );

            // Step 4: Import classroom capacities

            ClassroomImporter classroomImporter =
                    new ClassroomImporter(dataValidator);

            ImportResult<Classroom> classroomResult =
                    classroomImporter.importFile(
                            applicationState.getClassroomFile()
                    );

            if (!classroomResult.isSuccessful()) {

                handleImportFailure(
                        "Classroom Capacities",
                        classroomResult.getErrorSummary()
                );

                return;
            }

            List<Classroom> classrooms =
                    new ArrayList<>(
                            classroomResult.getItems()
                    );

            // Step 5: Check the complete imported dataset

            DataRepository candidateRepository =
                    new DataRepository();

            candidateRepository.replaceCourses(courses);
            candidateRepository.replaceStudents(students);
            candidateRepository.replaceClassrooms(classrooms);

            if (!candidateRepository.hasRequiredData()) {

                handleImportFailure(
                        "Input Data",
                        "The selected files do not contain "
                                + "sufficient data for exam scheduling."
                );

                return;
            }

            // Step 6: Update the shared repository
            // only after successful validation

            dataRepository.replaceCourses(courses);

            dataRepository.replaceStudents(students);

            dataRepository.replaceClassrooms(classrooms);

            updateImportStatus();

            importStatusLabel.setText(
                    "Data imported successfully."
            );

            dialogManager.showInformation(
                    "Import Successful",
                    buildImportedDataSummary()
            );

        } catch (RuntimeException e) {

            handleImportFailure(
                    "Unexpected Import Error",
                    e.getMessage() != null
                            ? e.getMessage()
                            : "An unexpected error occurred."
            );
        }
    }

    // Import error handling

    private void handleImportFailure(
            String source,
            String message) {

        updateImportStatus();

        importStatusLabel.setText(
                "Import failed: " + source
        );

        dialogManager.showError(
                "Import Failed",
                source + ":\n\n" + message
                        + "\n\nPreviously imported data "
                        + "has not been replaced."
        );
    }

    private void showMissingFilesWarning() {

        dialogManager.showWarning(
                "Missing or Invalid Files",
                "Please select both required CSV files "
                        + "and ensure all selected files "
                        + "are accessible."
        );
    }

    // Clear selection operations

    @FXML
    public void clearCourseListSelection() {

        applicationState.setCourseListFile(null);

        updateImportStatus();
    }

    @FXML
    public void clearStudentListSelection() {

        applicationState.setStudentListFile(null);

        updateImportStatus();
    }

    @FXML
    public void clearFileSelection() {

        applicationState.clearFileSelection();

        updateImportStatus();
    }

    // Clear imported data

    @FXML
    public void clearImportedData() {

        if (dataRepository.isEmpty()) {
            return;
        }

        boolean confirmed =
                dialogManager.showConfirmation(
                        "Clear Imported Data",
                        "Remove all imported data and "
                                + "the generated schedule?"
                );

        if (confirmed) {

            dataRepository.clear();

            updateImportStatus();

            importStatusLabel.setText(
                    "Imported data cleared."
            );
        }
    }

    // Status and button management

    public void updateImportStatus() {

        updateFileLabel(
                courseFileLabel,
                applicationState.getCourseFile()
        );

        updateFileLabel(
                classroomFileLabel,
                applicationState.getClassroomFile()
        );

        updateFileLabel(
                courseListFileLabel,
                applicationState.getCourseListFile()
        );

        updateFileLabel(
                studentListFileLabel,
                applicationState.getStudentListFile()
        );

        boolean filesReady = areFilesReady();

        boolean hasImportedData =
                !dataRepository.isEmpty();

        if (hasUnavailableSelectedFile()) {

            importStatusLabel.setText(
                    "A selected file is unavailable. "
                            + "Please select it again."
            );

        } else if (filesReady && hasImportedData) {

            importStatusLabel.setText(
                    "Data is available. "
                            + "Reimport to apply selected files."
            );

        } else if (filesReady) {

            importStatusLabel.setText(
                    "Required CSV files selected. "
                            + "Ready to import."
            );

        } else if (hasImportedData) {

            importStatusLabel.setText(
                    "Previously imported data is available."
            );

        } else {

            importStatusLabel.setText(
                    "Waiting for required input files."
            );
        }

        importedDataSummaryLabel.setText(
                hasImportedData
                        ? buildImportedDataSummary()
                        : "No data imported."
        );

        updateActionButtons();
    }

    private void updateFileLabel(Label label, File file) {

        if (file == null) {

            label.setText("No file selected");

        } else if (!isValidCsvFile(file)) {

            label.setText(
                    file.getName() + " (Unavailable)"
            );

        } else {

            label.setText(file.getName());
        }
    }

    private boolean hasUnavailableSelectedFile() {

        File[] files = {
                applicationState.getCourseFile(),
                applicationState.getClassroomFile(),
                applicationState.getCourseListFile(),
                applicationState.getStudentListFile()
        };

        for (File file : files) {

            if (file != null && !isValidCsvFile(file)) {
                return true;
            }
        }

        return false;
    }

    private String buildImportedDataSummary() {

        return "Courses: "
                + dataRepository.getCourses().size()
                + " | Students: "
                + dataRepository.getStudents().size()
                + " | Classrooms: "
                + dataRepository.getClassrooms().size();
    }

    private void updateActionButtons() {

        boolean filesReady = areFilesReady();

        boolean hasImportedData =
                !dataRepository.isEmpty();

        importDataButton.setDisable(
                !filesReady || hasImportedData
        );

        reimportDataButton.setDisable(
                !filesReady || !hasImportedData
        );

        clearDataButton.setDisable(
                !hasImportedData
        );
    }
}

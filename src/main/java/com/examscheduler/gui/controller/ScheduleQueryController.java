package com.examscheduler.gui.controller;

import com.examscheduler.data.DataRepository;
import com.examscheduler.gui.ApplicationState;
import com.examscheduler.gui.DialogManager;
import com.examscheduler.gui.model.ScheduleTableRow;
import com.examscheduler.query.ScheduleQueryService;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.TableColumn;

import java.time.LocalDate;
import java.time.LocalTime;

import com.examscheduler.model.Exam;
import com.examscheduler.model.ClassroomAssignment;
import com.examscheduler.scheduling.SchedulingConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.examscheduler.model.Classroom;

import java.util.Optional;
import java.util.Map;

import javafx.scene.control.TableCell;
import javafx.scene.control.Tooltip;

public class ScheduleQueryController {

    // Filter components

    @FXML
    private ComboBox<String> filterTypeComboBox;

    @FXML
    private TextField searchField;

    // Query action buttons

    @FXML
    private Button searchButton;

    @FXML
    private Button showAllButton;

    @FXML
    private Button resetFiltersButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Button clearResultsButton;

    // Schedule display components

    @FXML
    private TableView<ScheduleTableRow> scheduleTable;

    @FXML
    private TableColumn<ScheduleTableRow, Number> dayColumn;

    @FXML
    private TableColumn<ScheduleTableRow, LocalDate> dateColumn;

    @FXML
    private TableColumn<ScheduleTableRow, String> slotColumn;

    @FXML
    private TableColumn<ScheduleTableRow, LocalTime> startTimeColumn;

    @FXML
    private TableColumn<ScheduleTableRow, LocalTime> endTimeColumn;

    @FXML
    private TableColumn<ScheduleTableRow, String> courseColumn;

    @FXML
    private TableColumn<ScheduleTableRow, String> classroomColumn;

    @FXML
    private TableColumn<ScheduleTableRow, Number> studentCountColumn;


    @FXML
    private Label resultCountLabel;

    @FXML
    private Label queryStatusLabel;

    // Shared application state

    private final ApplicationState applicationState =
            ApplicationState.getInstance();

    private final DataRepository dataRepository =
            applicationState.getDataRepository();

    private final DialogManager dialogManager =
            new DialogManager();

    @FXML
    public void initialize() {

        initializeTable();

        initializeFilters();

        initializeActions();

        if (canQuerySchedule()) {

            displayFullSchedule();

        } else {

            clearSearchResults();
        }

        updateActionButtons();
    }


    // Table initialization

    private void initializeTable() {

        dayColumn.setCellValueFactory(
                cellData -> new ReadOnlyIntegerWrapper(
                        cellData.getValue().getDay()
                )
        );

        dateColumn.setCellValueFactory(
                cellData -> new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getDate()
                )
        );
        slotColumn.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(
                        cell.getValue().getSlot()
                )
        );

// Sort slot values numerically.
        slotColumn.setComparator(
                Comparator.comparingInt(
                        (String label) ->
                                Integer.parseInt(
                                        label.split("–", 2)[0]
                                )
                )
        );

        configureTextColumn(slotColumn);
        startTimeColumn.setCellValueFactory(
                cellData -> new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getStartTime()
                )
        );

        endTimeColumn.setCellValueFactory(
                cellData -> new ReadOnlyObjectWrapper<>(
                        cellData.getValue().getEndTime()
                )
        );

        courseColumn.setCellValueFactory(
                cellData -> new ReadOnlyStringWrapper(
                        cellData.getValue().getCourseCode()
                )
        );

        classroomColumn.setCellValueFactory(
                cellData -> new ReadOnlyStringWrapper(
                        cellData.getValue().getClassroomId()
                )
        );

        studentCountColumn.setCellValueFactory(
                cellData -> new ReadOnlyIntegerWrapper(
                        cellData.getValue().getStudentCount()
                )
        );

        scheduleTable.setEditable(false);
        scheduleTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        configureTextColumn(courseColumn);
        configureTextColumn(classroomColumn);
    }

    private void configureTextColumn(
            TableColumn<ScheduleTableRow, String> column) {

        column.setCellFactory(tableColumn -> new TableCell<>() {

            @Override
            protected void updateItem(String item, boolean empty) {

                super.updateItem(item, empty);

                if (empty || item == null) {

                    setText(null);
                    setTooltip(null);

                } else {

                    setText(item);
                    setTooltip(new Tooltip(item));
                }
            }
        });
    }



// Schedule table row conversion

    // Create a row showing the complete exam slot range.
    private ScheduleTableRow createTableRow(
            Exam exam,
            ClassroomAssignment assignment) {

        int start = exam.getStartSlot();
        int end = exam.getEndSlot();

        String range = start == end
                ? Integer.toString(start)
                : start + "–" + end;

        return buildRow(
                exam,
                assignment,
                range,
                start
        );
    }

    // Create a separate row for each occupied slot
// when displaying a daily schedule.
    private ScheduleTableRow createTableRow(
            Exam exam,
            ClassroomAssignment assignment,
            int slot) {

        return buildRow(
                exam,
                assignment,
                Integer.toString(slot),
                slot
        );
    }

    // Build the shared schedule table row.
    private ScheduleTableRow buildRow(
            Exam exam,
            ClassroomAssignment assignment,
            String slotLabel,
            int slotOrder) {

        SchedulingConfig config =
                applicationState.getSchedulingConfig();

        int slotDuration =
                config.getSlotDurationMinutes();

        LocalDate examDate =
                applicationState.getStartDate()
                        .plusDays(exam.getDay() - 1L);

        LocalTime examStartTime =
                applicationState.getDailyStartTime()
                        .plusMinutes(
                                (exam.getStartSlot() - 1L)
                                        * slotDuration
                        );

        LocalTime examEndTime =
                examStartTime.plusMinutes(
                        exam.getCourse()
                                .getExamDurationMinutes()
                );

        return new ScheduleTableRow(
                exam.getDay(),
                examDate,
                slotLabel,
                slotOrder,
                examStartTime,
                examEndTime,
                exam.getCourse().getCourseCode(),
                assignment.getClassroom().getClassroomId(),
                assignment.getStudentCount()
        );
    }

    private List<ScheduleTableRow> convertExamsToRows(
            List<Exam> exams) {

        List<ScheduleTableRow> rows =
                new ArrayList<>();

        if (!applicationState.hasConfiguration()
                || exams == null) {

            return rows;
        }

        for (Exam exam : exams) {

            if (exam == null || !exam.isScheduled()) {

                continue;
            }

            for (ClassroomAssignment assignment :
                    exam.getClassroomAssignments()) {

                rows.add(
                        createTableRow(exam, assignment)
                );
            }
        }

        sortScheduleRows(rows);

        return rows;
    }

    private void sortScheduleRows(
            List<ScheduleTableRow> rows) {

        rows.sort(
                Comparator
                        .comparingInt(
                                ScheduleTableRow::getDay
                        )
                        .thenComparingInt(
                                ScheduleTableRow::getSlotOrder
                        )
                        .thenComparing(
                                ScheduleTableRow::getStartTime
                        )
                        .thenComparing(
                                ScheduleTableRow::getCourseCode
                        )
                        .thenComparing(
                                ScheduleTableRow::getClassroomId
                        )
        );
    }

    private void displayScheduleRows(
            List<ScheduleTableRow> rows,
            String statusMessage) {

        scheduleTable.getItems().setAll(rows);

        updateResultCount();

        if (rows.isEmpty()) {

            queryStatusLabel.setText(
                    "No results found."
            );

        } else {

            queryStatusLabel.setText(
                    statusMessage
            );
        }

        updateActionButtons();
    }

    // Filter management

    private void initializeFilters() {

        filterTypeComboBox.getItems().setAll(
                "Student",
                "Course",
                "Classroom",
                "Day"
        );

        filterTypeComboBox.setDisable(false);

        filterTypeComboBox.setOnAction(
                event -> updateSearchField()
        );

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        updateActionButtons()
        );

        updateSearchField();
    }

    private void initializeActions() {

        searchButton.setOnAction(
                event -> searchSchedule()
        );

        searchField.setOnAction(event -> {

            if (!searchButton.isDisabled()) {

                searchSchedule();
            }
        });

        resetFiltersButton.setDisable(false);
    }

    private void updateSearchField() {

        String filterType =
                filterTypeComboBox.getValue();

        searchField.clear();

        if (filterType == null) {

            searchField.setDisable(true);

            searchField.setPromptText(
                    "Select a filter type first"
            );

        } else {

            searchField.setDisable(false);

            switch (filterType) {

                case "Student":
                    searchField.setPromptText(
                            "Enter student ID"
                    );
                    break;

                case "Course":
                    searchField.setPromptText(
                            "Enter course code"
                    );
                    break;

                case "Classroom":
                    searchField.setPromptText(
                            "Enter classroom ID"
                    );
                    break;

                case "Day":
                    searchField.setPromptText(
                            "Enter exam day number"
                    );
                    break;

                default:
                    searchField.setPromptText(
                            "Enter search value"
                    );
            }
        }

        updateActionButtons();
    }

    // Schedule availability

    private boolean hasGeneratedSchedule() {

        return dataRepository.hasSchedule();
    }

    private ScheduleQueryService createQueryService() {

        return new ScheduleQueryService(
                dataRepository.getSchedule()
        );
    }

    private boolean canQuerySchedule() {

        return hasGeneratedSchedule()
                && applicationState.hasConfiguration();
    }

    // Button state management

    private void updateActionButtons() {

        boolean queryAvailable =
                canQuerySchedule();

        boolean validSearchInput =
                filterTypeComboBox.getValue() != null
                        && !searchField.getText()
                        .trim().isEmpty();

        searchButton.setDisable(
                !queryAvailable || !validSearchInput
        );

        showAllButton.setDisable(
                !queryAvailable
        );

        refreshButton.setDisable(
                !queryAvailable
        );

        clearResultsButton.setDisable(
                scheduleTable.getItems().isEmpty()
        );
    }

    // Search management

    @FXML
    public void searchSchedule() {

        if (!canQuerySchedule()) {

            showQueryUnavailable();

            return;
        }

        String filterType =
                filterTypeComboBox.getValue();

        String searchValue =
                searchField.getText().trim();

        if (filterType == null
                || searchValue.isEmpty()) {

            dialogManager.showWarning(
                    "Missing Search Input",
                    "Please select a filter type "
                            + "and enter a search value."
            );

            return;
        }

        switch (filterType) {

            case "Student":
                displayStudentSchedule(searchValue);
                break;

            case "Course":
                displayCourseSchedule(searchValue);
                break;

            case "Classroom":
                displayClassroomSchedule(searchValue);
                break;

            case "Day":
                searchByDay(searchValue);
                break;

            default:
                dialogManager.showWarning(
                        "Invalid Filter",
                        "Please select a valid filter type."
                );
        }
    }

    // Day input validation

    private void searchByDay(String searchValue) {

        try {

            int day = Integer.parseInt(searchValue);

            if (day <= 0) {

                dialogManager.showWarning(
                        "Invalid Day",
                        "Please enter a positive exam day number."
                );

                return;
            }

            if (applicationState.hasConfiguration()) {

                int numberOfDays =
                        applicationState
                                .getSchedulingConfig()
                                .getNumberOfDays();

                if (day > numberOfDays) {

                    dialogManager.showWarning(
                            "Invalid Day",
                            "Please enter a day between 1 and "
                                    + numberOfDays + "."
                    );

                    return;
                }
            }

            displayDaySchedule(day);

        } catch (NumberFormatException e) {

            dialogManager.showWarning(
                    "Invalid Day",
                    "The exam day must be a valid whole number."
            );
        }
    }

    // Schedule query operations
    @FXML
    public void displayFullSchedule() {

        if (!canQuerySchedule()) {

            showQueryUnavailable();

            return;
        }

        filterTypeComboBox
                .getSelectionModel()
                .clearSelection();

        updateSearchField();

        List<ScheduleTableRow> rows =
                convertExamsToRows(
                        dataRepository.getSchedule()
                );

        displayScheduleRows(
                rows,
                "Showing the full exam schedule."
        );
    }

    public void displayStudentSchedule(String studentId) {

        if (!canQuerySchedule()) {

            showQueryUnavailable();

            return;
        }

        String id = studentId.trim();

        ScheduleQueryService queryService =
                createQueryService();

        List<Exam> exams =
                queryService.getStudentSchedule(id);

        List<ScheduleTableRow> rows =
                new ArrayList<>();

        boolean missingAssignment = false;

        for (Exam exam : exams) {

            Optional<Classroom> studentClassroom =
                    queryService.getStudentClassroom(
                            id,
                            exam.getCourse().getCourseCode()
                    );

            if (studentClassroom.isEmpty()) {

                missingAssignment = true;

                continue;
            }

            String classroomId =
                    studentClassroom.get().getClassroomId();

            for (ClassroomAssignment assignment :
                    exam.getClassroomAssignments()) {

                if (assignment.getClassroom()
                        .getClassroomId()
                        .equals(classroomId)
                        && assignment.containsStudent(id)) {

                    rows.add(
                            createTableRow(exam, assignment)
                    );

                    break;
                }
            }
        }

        sortScheduleRows(rows);

        displayScheduleRows(
                rows,
                "Showing exam schedule for student: " + id
        );

        if (missingAssignment) {

            queryStatusLabel.setText(
                    "Some exams have no classroom assignment "
                            + "for student: " + id
            );

            dialogManager.showWarning(
                    "Missing Classroom Assignment",
                    "A classroom assignment could not be found "
                            + "for one or more exams."
            );
        }
    }


    public void displayCourseSchedule(String courseCode) {

        if (!canQuerySchedule()) {

            showQueryUnavailable();

            return;
        }

        String code = courseCode.trim();

        ScheduleQueryService queryService =
                createQueryService();

        Optional<Exam> exam =
                queryService.getCourseSchedule(code);

        List<ScheduleTableRow> rows =
                new ArrayList<>();

        if (exam.isPresent()) {

            rows = convertExamsToRows(
                    List.of(exam.get())
            );
        }

        displayScheduleRows(
                rows,
                "Showing exam schedule for course: " + code
        );
    }

    public void displayClassroomSchedule(String classroomId) {

        if (!canQuerySchedule()) {

            showQueryUnavailable();

            return;
        }

        String id = classroomId.trim();

        ScheduleQueryService queryService =
                createQueryService();

        List<Exam> exams =
                queryService.getClassroomSchedule(id);

        List<ScheduleTableRow> rows =
                new ArrayList<>();

        for (Exam exam : exams) {

            for (ClassroomAssignment assignment :
                    exam.getClassroomAssignments()) {

                if (assignment.getClassroom()
                        .getClassroomId()
                        .equals(id)) {

                    rows.add(
                            createTableRow(exam, assignment)
                    );
                }
            }
        }

        sortScheduleRows(rows);

        displayScheduleRows(
                rows,
                "Showing exam schedule for classroom: " + id
        );
    }

    public void displayDaySchedule(int day) {

        if (!canQuerySchedule()) {

            showQueryUnavailable();

            return;
        }

        ScheduleQueryService queryService =
                createQueryService();

        List<ScheduleTableRow> rows =
                new ArrayList<>();

        // Preserve the slot grouping returned
        // by the scheduling query service.
        for (Map.Entry<Integer, List<Exam>> entry :
                queryService.getDaySchedule(day).entrySet()) {

            int slot = entry.getKey();

            for (Exam exam : entry.getValue()) {

                for (ClassroomAssignment assignment :
                        exam.getClassroomAssignments()) {

                    rows.add(
                            createTableRow(
                                    exam,
                                    assignment,
                                    slot
                            )
                    );
                }
            }
        }

        // Prevent previous column sorting from
        // interfering with daily slot grouping.
        scheduleTable.getSortOrder().clear();

        sortScheduleRows(rows);

        displayScheduleRows(
                rows,
                "Showing exam schedule for day: " + day
        );
    }

    @FXML
    public void refreshScheduleView() {

        if (!canQuerySchedule()) {

            clearSearchResults();

            showQueryUnavailable();

            return;
        }

        String filterType =
                filterTypeComboBox.getValue();

        String searchValue =
                searchField.getText().trim();

        if (filterType != null
                && !searchValue.isEmpty()) {

            searchSchedule();

        } else {

            displayFullSchedule();
        }
    }


    // Result management
    @FXML
    public void clearSearchResults() {

        scheduleTable.getItems().clear();

        updateResultCount();

        if (canQuerySchedule()) {

            queryStatusLabel.setText(
                    "Results cleared. "
                            + "Select a filter or view the full schedule."
            );

        } else {

            updateQueryStatus();
        }

        updateActionButtons();
    }

    @FXML
    public void resetFilters() {

        if (canQuerySchedule()) {

            displayFullSchedule();

        } else {

            filterTypeComboBox
                    .getSelectionModel()
                    .clearSelection();

            updateSearchField();

            clearSearchResults();
        }
    }

    private void updateResultCount() {

        int count = scheduleTable.getItems().size();

        resultCountLabel.setText(
                count + (count == 1
                        ? " result"
                        : " results")
        );
    }

    // Query status management
    private void updateQueryStatus() {

        if (!hasGeneratedSchedule()) {

            queryStatusLabel.setText(
                    "No schedule has been generated yet."
            );

        } else if (!applicationState.hasConfiguration()) {

            queryStatusLabel.setText(
                    "Exam configuration is not available."
            );

        } else {

            queryStatusLabel.setText(
                    "Select a filter or view the full schedule."
            );
        }
    }


    private void showQueryUnavailable() {

        updateQueryStatus();

        updateActionButtons();

        if (!hasGeneratedSchedule()) {

            dialogManager.showWarning(
                    "Schedule Unavailable",
                    "Please generate an exam schedule "
                            + "before viewing or filtering results."
            );

        } else if (!applicationState.hasConfiguration()) {

            dialogManager.showWarning(
                    "Configuration Unavailable",
                    "Please configure the exam period "
                            + "before viewing the schedule."
            );
        }
    }

}

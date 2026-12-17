package com.examscheduler.gui;

import com.examscheduler.data.DataRepository;
import com.examscheduler.scheduling.SchedulingConfig;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public final class ApplicationState {

    // Single shared application state
    private static final ApplicationState INSTANCE =
            new ApplicationState();

    // Shared data repository
    private final DataRepository dataRepository =
            new DataRepository();

    // Saved exam configuration
    private SchedulingConfig schedulingConfig;
    private LocalDate startDate;
    private LocalTime dailyStartTime;

    // Selected CSV files
    private File courseFile;
    private File classroomFile;
    private File courseListFile;
    private File studentListFile;

    // Prevent external instance creation
    private ApplicationState() {
    }

    public static ApplicationState getInstance() {
        return INSTANCE;
    }

    // Repository management

    public DataRepository getDataRepository() {
        return dataRepository;
    }

    // Configuration management
    public boolean isConfigurationChanged(
            SchedulingConfig schedulingConfig,
            LocalDate startDate,
            LocalTime dailyStartTime) {

        return !hasConfiguration()
                || this.schedulingConfig.getNumberOfDays()
                != schedulingConfig.getNumberOfDays()
                || this.schedulingConfig.getSlotsPerDay()
                != schedulingConfig.getSlotsPerDay()
                || this.schedulingConfig.getSlotDurationMinutes()
                != schedulingConfig.getSlotDurationMinutes()
                || !Objects.equals(this.startDate, startDate)
                || !Objects.equals(
                this.dailyStartTime,
                dailyStartTime
        );
    }

    public void saveConfiguration(
            SchedulingConfig schedulingConfig,
            LocalDate startDate,
            LocalTime dailyStartTime) {

        Objects.requireNonNull(schedulingConfig);
        Objects.requireNonNull(startDate);
        Objects.requireNonNull(dailyStartTime);

        boolean configurationChanged =
                isConfigurationChanged(
                        schedulingConfig,
                        startDate,
                        dailyStartTime
                );

        this.schedulingConfig = schedulingConfig;
        this.startDate = startDate;
        this.dailyStartTime = dailyStartTime;

        // Previously generated schedules are no longer
        // valid when the configuration changes.
        if (configurationChanged) {
            dataRepository.invalidateSchedule();
        }
    }

    public SchedulingConfig getSchedulingConfig() {
        return schedulingConfig;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalTime getDailyStartTime() {
        return dailyStartTime;
    }

    public boolean hasConfiguration() {

        return schedulingConfig != null
                && startDate != null
                && dailyStartTime != null;
    }

    public void clearConfiguration() {

        schedulingConfig = null;
        startDate = null;
        dailyStartTime = null;

        // Invalidate the schedule when configuration
        // is removed.
        dataRepository.invalidateSchedule();
    }

    // File selection management
    public void setCourseListFile(File courseListFile) {
        this.courseListFile = courseListFile;
    }

    public File getCourseListFile() {
        return courseListFile;
    }

    public void setStudentListFile(File studentListFile) {
        this.studentListFile = studentListFile;
    }

    public File getStudentListFile() {
        return studentListFile;
    }

    public void setCourseFile(File courseFile) {
        this.courseFile = courseFile;
    }

    public File getCourseFile() {
        return courseFile;
    }

    public void setClassroomFile(File classroomFile) {
        this.classroomFile = classroomFile;
    }

    public File getClassroomFile() {
        return classroomFile;
    }
    public void clearFileSelection() {

        courseFile = null;
        classroomFile = null;
        courseListFile = null;
        studentListFile = null;
    }
}

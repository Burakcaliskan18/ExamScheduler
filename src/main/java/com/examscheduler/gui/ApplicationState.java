package com.examscheduler.gui;

import com.examscheduler.scheduling.SchedulingConfig;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public final class ApplicationState {

    // Single shared application state
    private static final ApplicationState INSTANCE =
            new ApplicationState();

    // Saved exam configuration
    private SchedulingConfig schedulingConfig;
    private LocalDate startDate;
    private LocalTime dailyStartTime;

    // Selected CSV files
    private File courseFile;
    private File classroomFile;

    // Prevent external instance creation
    private ApplicationState() {
    }

    public static ApplicationState getInstance() {
        return INSTANCE;
    }

    // Configuration management

    public void saveConfiguration(
            SchedulingConfig schedulingConfig,
            LocalDate startDate,
            LocalTime dailyStartTime) {

        Objects.requireNonNull(schedulingConfig);
        Objects.requireNonNull(startDate);
        Objects.requireNonNull(dailyStartTime);

        this.schedulingConfig = schedulingConfig;
        this.startDate = startDate;
        this.dailyStartTime = dailyStartTime;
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
    }

    // File selection management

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
    }
}

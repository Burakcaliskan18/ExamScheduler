
package com.examscheduler.gui;

import com.examscheduler.scheduling.SchedulingConfig;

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

    // Prevent external instance creation
    private ApplicationState() {
    }

    public static ApplicationState getInstance() {
        return INSTANCE;
    }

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
}

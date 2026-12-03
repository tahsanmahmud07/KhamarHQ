package com.khamar.config;

import com.khamar.exception.ConfigurationException;

/**
 * Task generation rules from {@code config/task-rules.properties}: weigh-in interval and how far ahead
 * (in days) care tasks are generated.
 */
public final class TaskRules {

    public static final String RESOURCE = "config/task-rules.properties";

    private final int weighInEveryDays;
    private final int scheduleHorizonDays;

    public TaskRules(AppConfig config) {
        this.weighInEveryDays = config.requireInt("weigh-in.every-days");
        this.scheduleHorizonDays = config.requireInt("schedule.horizon-days");
        if (weighInEveryDays <= 0 || scheduleHorizonDays <= 0) {
            throw new ConfigurationException("weigh-in.every-days and schedule.horizon-days in " + RESOURCE + " must be positive");
        }
    }

    public static TaskRules load() {
        return new TaskRules(AppConfig.load(RESOURCE));
    }

    public int weighInEveryDays() {
        return weighInEveryDays;
    }

    public int scheduleHorizonDays() {
        return scheduleHorizonDays;
    }
}

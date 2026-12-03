package com.khamar.domain.enums;

/** Kind of an entry in an animal's care schedule. Each kind maps to the {@link TaskType} created for it. */
public enum DoseType {
    VACCINE(TaskType.VACCINE),
    DEWORMING(TaskType.HEALTH),
    BREEDING_CHECK(TaskType.HEALTH);

    private final TaskType taskType;

    DoseType(TaskType taskType) {
        this.taskType = taskType;
    }

    /** @return the task type used when a task is generated for this kind of dose. */
    public TaskType taskType() {
        return taskType;
    }
}

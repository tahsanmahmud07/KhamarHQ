package com.khamar.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.khamar.domain.enums.TaskType;
import com.khamar.util.Ids;
import com.khamar.util.Validation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A farm task. {@code title} is an i18n key (for example {@code roadmap.step.prepare-shed} or {@code vaccine.fmd})
 * so it can be shown in any language. {@code animalId} is {@code null} for farm-level tasks.
 */
public final class Task implements Identifiable {

    private final String id;
    private final String title;
    private final LocalDate dueDate;
    private boolean done;
    private final String animalId;
    private final TaskType type;

    public Task(String title, LocalDate dueDate, String animalId, TaskType type) {
        this(Ids.newId(), title, dueDate, false, animalId, type);
    }

    @JsonCreator
    Task(@JsonProperty("id") String id,
         @JsonProperty("title") String title,
         @JsonProperty("dueDate") LocalDate dueDate,
         @JsonProperty("done") boolean done,
         @JsonProperty("animalId") String animalId,
         @JsonProperty("type") TaskType type) {
        this.id = Validation.requireNonBlank(id, "id");
        this.title = Validation.requireNonBlank(title, "title");
        this.dueDate = Validation.requireNonNull(dueDate, "dueDate");
        this.done = done;
        this.animalId = Validation.trimToNull(animalId);
        this.type = Validation.requireNonNull(type, "type");
    }

    public void markDone() {
        this.done = true;
    }

    /** @return {@code true} if the task is not done and its due date is before today (according to the clock). */
    public boolean isOverdue(Clock clock) {
        Validation.requireNonNull(clock, "clock");
        return !done && dueDate.isBefore(LocalDate.now(clock));
    }

    /** @return {@code true} if both tasks describe the same work (title, due date, animal and type). */
    public boolean sameWorkAs(Task other) {
        return other != null
                && title.equals(other.title)
                && dueDate.equals(other.dueDate)
                && Objects.equals(animalId, other.animalId)
                && type == other.type;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public boolean isDone() {
        return done;
    }

    public String getAnimalId() {
        return animalId;
    }

    public TaskType getType() {
        return type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof Task other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Task{id='" + id + "', title='" + title + "', dueDate=" + dueDate + ", done=" + done
                + ", animalId=" + animalId + ", type=" + type + "}";
    }
}

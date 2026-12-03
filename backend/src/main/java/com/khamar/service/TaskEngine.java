package com.khamar.service;

import com.khamar.config.TaskRules;
import com.khamar.domain.Animal;
import com.khamar.domain.Farm;
import com.khamar.domain.Task;
import com.khamar.domain.VaccineDose;
import com.khamar.domain.enums.TaskType;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.repository.Repository;
import com.khamar.util.Validation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Task scheduling. "Today" always comes from the injected {@link Clock}. Every method that changes data saves the
 * farm through {@code Repository<Farm>}.
 */
public final class TaskEngine {

    /** Weekly view: today plus the next six days (seven calendar days). */
    private static final int WEEK_DAYS = 7;

    private final Clock clock;
    private final Repository<Farm> farms;
    private final TaskRules rules;

    public TaskEngine(Clock clock, Repository<Farm> farms) {
        this(clock, farms, TaskRules.load());
    }

    public TaskEngine(Clock clock, Repository<Farm> farms, TaskRules rules) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.farms = Objects.requireNonNull(farms, "farms");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    /** @return open tasks due from today up to and including today + 6 days, sorted by due date. */
    public List<Task> weeklyTasks(Farm farm) {
        LocalDate today = today();
        LocalDate end = today.plusDays(WEEK_DAYS - 1L);
        return openTasks(farm, t -> !t.getDueDate().isBefore(today) && !t.getDueDate().isAfter(end));
    }

    /** @return open tasks whose due date is before today, sorted by due date. */
    public List<Task> overdueTasks(Farm farm) {
        return openTasks(farm, t -> t.isOverdue(clock));
    }

    /** @return open tasks due today or tomorrow, sorted by due date. */
    public List<Task> dueReminders(Farm farm) {
        LocalDate today = today();
        LocalDate tomorrow = today.plusDays(1);
        return openTasks(farm, t -> t.getDueDate().equals(today) || t.getDueDate().equals(tomorrow));
    }

    private List<Task> openTasks(Farm farm, Predicate<Task> filter) {
        Validation.requireNonNull(farm, "farm");
        return farm.getTasks().stream()
                .filter(t -> !t.isDone())
                .filter(filter)
                .sorted(Comparator.comparing(Task::getDueDate).thenComparing(Task::getTitle))
                .toList();
    }

    /**
     * Generates care tasks for an animal of the farm, from today up to {@code schedule.horizon-days} ahead:
     * <ul>
     *   <li>one task per due date of each entry of {@link Animal#vaccineSchedule()} (birth is estimated as
     *       {@code acquiredOn - ageMonths}; repeating doses produce every occurrence in the window; one-time
     *       doses whose date has passed are skipped);</li>
     *   <li>a weigh-in task every {@code weigh-in.every-days} days counted from {@code acquiredOn}.</li>
     * </ul>
     * Tasks that already exist (same title, date, animal and type) are not added again.
     */
    public void generateAnimalTasks(Animal animal, Farm farm) {
        Validation.requireNonNull(animal, "animal");
        Validation.requireNonNull(farm, "farm");
        SpeciesSupport.requireSupported(animal.getSpecies());
        if (farm.findAnimal(animal.getId()).isEmpty()) {
            throw new InvalidInputException(MessageKeys.ERROR_ANIMAL_NOT_FOUND, animal.getId());
        }
        LocalDate today = today();
        LocalDate horizon = today.plusDays(rules.scheduleHorizonDays());
        LocalDate birth = animal.getAcquiredOn().minusMonths(animal.getAgeMonths());
        List<Task> candidates = new ArrayList<>();

        for (VaccineDose dose : animal.vaccineSchedule()) {
            LocalDate first = birth.plusMonths(dose.dueAtAgeMonths());
            if (dose.repeatEveryMonths() == null) {
                if (!first.isBefore(today) && !first.isAfter(horizon)) {
                    candidates.add(new Task(dose.vaccineName(), first, animal.getId(), dose.type().taskType()));
                }
                continue;
            }
            long k = 0;
            LocalDate due = first;
            while (due.isBefore(today)) {
                k++;
                due = first.plusMonths(k * dose.repeatEveryMonths());
            }
            while (!due.isAfter(horizon)) {
                candidates.add(new Task(dose.vaccineName(), due, animal.getId(), dose.type().taskType()));
                k++;
                due = first.plusMonths(k * dose.repeatEveryMonths());
            }
        }

        int every = rules.weighInEveryDays();
        LocalDate weigh = animal.getAcquiredOn().plusDays(every);
        while (weigh.isBefore(today)) {
            weigh = weigh.plusDays(every);
        }
        while (!weigh.isAfter(horizon)) {
            candidates.add(new Task(MessageKeys.TASK_WEIGH, weigh, animal.getId(), TaskType.WEIGH));
            weigh = weigh.plusDays(every);
        }
        addTasks(farm, candidates);
    }

    /**
     * Adds tasks that do not duplicate existing work and saves the farm.
     *
     * @return the tasks that were actually added
     */
    public List<Task> addTasks(Farm farm, List<Task> tasks) {
        Validation.requireNonNull(farm, "farm");
        Validation.requireNonNull(tasks, "tasks");
        List<Task> added = new ArrayList<>();
        for (Task task : tasks) {
            Validation.requireNonNull(task, "task");
            boolean duplicate = farm.getTasks().stream().anyMatch(task::sameWorkAs);
            if (!duplicate) {
                farm.addTask(task);
                added.add(task);
            }
        }
        farms.save(farm);
        return List.copyOf(added);
    }

    /** Marks the task as done and saves the farm. */
    public void complete(Farm farm, String taskId) {
        Validation.requireNonNull(farm, "farm");
        Validation.requireNonBlank(taskId, "taskId");
        Task task = farm.findTask(taskId)
                .orElseThrow(() -> new InvalidInputException(MessageKeys.ERROR_TASK_NOT_FOUND, taskId));
        task.markDone();
        farms.save(farm);
    }
}

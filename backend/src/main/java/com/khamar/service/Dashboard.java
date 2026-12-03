package com.khamar.service;

import com.khamar.domain.Animal;
import com.khamar.domain.Farm;
import com.khamar.domain.Task;
import com.khamar.domain.enums.Species;
import com.khamar.util.Validation;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Builds a {@link DashboardSummary} from the finance tracker and the task engine. */
public final class Dashboard {

    private final FinanceTracker financeTracker;
    private final TaskEngine taskEngine;

    public Dashboard(FinanceTracker financeTracker, TaskEngine taskEngine) {
        this.financeTracker = Objects.requireNonNull(financeTracker, "financeTracker");
        this.taskEngine = Objects.requireNonNull(taskEngine, "taskEngine");
    }

    public DashboardSummary summary(Farm farm) {
        Validation.requireNonNull(farm, "farm");
        Map<Species, Long> bySpecies = new EnumMap<>(Species.class);
        for (Animal animal : farm.getAnimals()) {
            bySpecies.merge(animal.getSpecies(), 1L, Long::sum);
        }
        int open = (int) farm.getTasks().stream().filter(t -> !t.isDone()).count();
        int overdue = taskEngine.overdueTasks(farm).size();
        return new DashboardSummary(bySpecies, open, overdue,
                financeTracker.totalExpense(farm),
                financeTracker.totalIncome(farm),
                financeTracker.profitForFarm(farm));
    }

    /** @return the number of tasks that are already done (helper for progress displays). */
    public long completedTasks(Farm farm) {
        Validation.requireNonNull(farm, "farm");
        return farm.getTasks().stream().filter(Task::isDone).count();
    }
}

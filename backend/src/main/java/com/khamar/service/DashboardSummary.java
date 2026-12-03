package com.khamar.service;

import com.khamar.domain.enums.Species;

import java.math.BigDecimal;
import java.util.Map;

/** Snapshot of a farm for the dashboard. */
public record DashboardSummary(Map<Species, Long> animalsBySpecies,
                               int openTasks,
                               int overdueTasks,
                               BigDecimal totalExpense,
                               BigDecimal totalIncome,
                               BigDecimal profit) {

    public DashboardSummary {
        animalsBySpecies = Map.copyOf(animalsBySpecies);
    }
}

package com.khamar.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/** Farm, dashboard, roadmap, and ROI calculator DTO records. */
public final class FarmDtos {

    private FarmDtos() {
    }

    public record CreateFarmRequest(String name, String goal, BigDecimal budget) {
    }

    public record FarmDto(String id, String ownerId, String name, String goal, BigDecimal budget,
                          int animalCount, int taskCount, int transactionCount) {
    }

    public record DashboardDto(Map<String, Long> animalsBySpecies, int openTasks, int overdueTasks,
                               BigDecimal totalExpense, BigDecimal totalIncome, BigDecimal profit) {
    }

    public record RoadmapRequest(BigDecimal budget, LocalDate startDate) {
    }

    public record RoiRequest(BigDecimal purchase, BigDecimal shed, BigDecimal equipment, BigDecimal otherSetup,
                             BigDecimal feed, BigDecimal labor, BigDecimal medicine, BigDecimal other,
                             BigDecimal expectedUnits, BigDecimal pricePerUnit, Integer horizonMonths) {
    }

    public record RoiResultDto(BigDecimal totalInvestment, BigDecimal monthlyCost, BigDecimal monthlyRevenue,
                               Integer breakEvenMonths, BigDecimal roiPercent) {
    }
}

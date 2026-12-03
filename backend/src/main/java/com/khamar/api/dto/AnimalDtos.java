package com.khamar.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Animal, weight history, health record, feed plan, and Qurbani target DTO records. */
public final class AnimalDtos {

    private AnimalDtos() {
    }

    public record CreateAnimalRequest(String species, String name, Integer ageMonths, Double weightKg,
                                      String goal, LocalDate acquiredOn) {
    }

    public record AnimalDto(String id, String name, String species, String goal, int ageMonths,
                            double weightKg, LocalDate acquiredOn) {
    }

    public record WeightEntryDto(LocalDate date, double kg) {
    }

    public record HealthRecordDto(String symptom, LocalDate date, String severity, String note) {
    }

    public record VaccineDoseDto(String vaccineName, String label, String type,
                                 int dueAtAgeMonths, Integer repeatEveryMonths) {
    }

    public record AnimalDetailDto(String id, String name, String species, String goal, int ageMonths,
                                  double weightKg, LocalDate acquiredOn,
                                  List<WeightEntryDto> weightHistory,
                                  List<HealthRecordDto> healthRecords,
                                  List<VaccineDoseDto> careSchedule) {
    }

    public record LogWeightRequest(LocalDate date, Double kg) {
    }

    public record AddHealthRecordRequest(String symptom, LocalDate date, String severity, String note) {
    }

    public record FeedItemDto(String feedKey, String feedName, double kgPerDay) {
    }

    public record FeedPlanDto(List<FeedItemDto> items, BigDecimal dailyCost) {
    }

    public record QurbaniTargetRequest(Double targetKg, LocalDate targetDate) {
    }

    public record FatteningTargetDto(int daysLeft, double requiredDailyGainKg, boolean realistic) {
    }
}

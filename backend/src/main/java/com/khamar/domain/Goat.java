package com.khamar.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.khamar.config.VaccineScheduleConfig;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Species;

import java.time.LocalDate;
import java.util.List;

/** A goat. Its care schedule comes from the {@code goat.*} entries of {@code config/vaccine-schedule.properties}. */
public class Goat extends Animal {

    public Goat(String name, Goal goal, int ageMonths, double weightKg, LocalDate acquiredOn) {
        super(name, Species.GOAT, goal, ageMonths, weightKg, acquiredOn);
    }

    @JsonCreator
    Goat(@JsonProperty("id") String id,
         @JsonProperty("name") String name,
         @JsonProperty("goal") Goal goal,
         @JsonProperty("ageMonths") int ageMonths,
         @JsonProperty("weightKg") double weightKg,
         @JsonProperty("acquiredOn") LocalDate acquiredOn,
         @JsonProperty("weightHistory") List<WeightEntry> weightHistory,
         @JsonProperty("healthRecords") List<HealthRecord> healthRecords) {
        super(id, name, Species.GOAT, goal, ageMonths, weightKg, acquiredOn, weightHistory, healthRecords);
    }

    /** @return the goat schedule (vaccines, deworming and breeding checks) from configuration. */
    @Override
    public List<VaccineDose> vaccineSchedule() {
        return VaccineScheduleConfig.defaults().dosesFor(Species.GOAT);
    }
}

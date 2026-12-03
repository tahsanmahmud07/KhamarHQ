package com.khamar.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.khamar.config.VaccineScheduleConfig;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Species;

import java.time.LocalDate;
import java.util.List;

/** A cow. Its care schedule comes from the {@code cow.*} entries of {@code config/vaccine-schedule.properties}. */
public class Cow extends Animal {

    public Cow(String name, Goal goal, int ageMonths, double weightKg, LocalDate acquiredOn) {
        super(name, Species.COW, goal, ageMonths, weightKg, acquiredOn);
    }

    @JsonCreator
    Cow(@JsonProperty("id") String id,
        @JsonProperty("name") String name,
        @JsonProperty("goal") Goal goal,
        @JsonProperty("ageMonths") int ageMonths,
        @JsonProperty("weightKg") double weightKg,
        @JsonProperty("acquiredOn") LocalDate acquiredOn,
        @JsonProperty("weightHistory") List<WeightEntry> weightHistory,
        @JsonProperty("healthRecords") List<HealthRecord> healthRecords) {
        super(id, name, Species.COW, goal, ageMonths, weightKg, acquiredOn, weightHistory, healthRecords);
    }

    /** @return the cow schedule (vaccines, deworming and breeding checks) from configuration. */
    @Override
    public List<VaccineDose> vaccineSchedule() {
        return VaccineScheduleConfig.defaults().dosesFor(Species.COW);
    }
}

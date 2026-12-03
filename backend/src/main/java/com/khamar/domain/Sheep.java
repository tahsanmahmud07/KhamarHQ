package com.khamar.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Species;

import java.time.LocalDate;
import java.util.List;

/**
 * A sheep. Planned for a future version: the class compiles and can be stored, but its schedule is empty and the
 * services reject it with {@link com.khamar.exception.UnsupportedSpeciesException}.
 */
public class Sheep extends Animal {

    public Sheep(String name, Goal goal, int ageMonths, double weightKg, LocalDate acquiredOn) {
        super(name, Species.SHEEP, goal, ageMonths, weightKg, acquiredOn);
    }

    @JsonCreator
    Sheep(@JsonProperty("id") String id,
          @JsonProperty("name") String name,
          @JsonProperty("goal") Goal goal,
          @JsonProperty("ageMonths") int ageMonths,
          @JsonProperty("weightKg") double weightKg,
          @JsonProperty("acquiredOn") LocalDate acquiredOn,
          @JsonProperty("weightHistory") List<WeightEntry> weightHistory,
          @JsonProperty("healthRecords") List<HealthRecord> healthRecords) {
        super(id, name, Species.SHEEP, goal, ageMonths, weightKg, acquiredOn, weightHistory, healthRecords);
    }

    /** @return an empty schedule (planned for a future version). */
    @Override
    public List<VaccineDose> vaccineSchedule() {
        return List.of();
    }
}

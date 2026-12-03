package com.khamar.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Species;
import com.khamar.util.Ids;
import com.khamar.util.Validation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Abstract base class of all animals (abstraction + inheritance).
 * <p>
 * {@code ageMonths} is the age at {@code acquiredOn}. The id is generated once and never changes.
 * Subclasses define their own care schedule by overriding {@link #vaccineSchedule()} (polymorphism).
 * Jackson type information ({@code kind}) lets {@link Cow}, {@link Goat} and {@link Sheep} round-trip.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "kind")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Cow.class, name = "COW"),
        @JsonSubTypes.Type(value = Goat.class, name = "GOAT"),
        @JsonSubTypes.Type(value = Sheep.class, name = "SHEEP")
})
public abstract class Animal implements Identifiable {

    private final String id;
    private String name;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private final Species species;
    private Goal goal;
    private int ageMonths;
    private double weightKg;
    private final LocalDate acquiredOn;
    private final List<WeightEntry> weightHistory = new ArrayList<>();
    private final List<HealthRecord> healthRecords = new ArrayList<>();

    /** Creates a new animal with a generated id; the initial weight is recorded at {@code acquiredOn}. */
    protected Animal(String name, Species species, Goal goal, int ageMonths, double weightKg, LocalDate acquiredOn) {
        this(Ids.newId(), name, species, goal, ageMonths, weightKg, acquiredOn,
                initialHistory(acquiredOn, weightKg), List.of());
    }

    /** Restores an existing animal (used by persistence). */
    protected Animal(String id, String name, Species species, Goal goal, int ageMonths, double weightKg,
                     LocalDate acquiredOn, List<WeightEntry> weightHistory, List<HealthRecord> healthRecords) {
        this.id = Validation.requireNonBlank(id, "id");
        this.name = Validation.requireNonBlank(name, "name");
        this.species = Validation.requireNonNull(species, "species");
        this.goal = Validation.requireNonNull(goal, "goal");
        this.ageMonths = Validation.requireNonNegative(ageMonths, "ageMonths");
        this.weightKg = Validation.requirePositive(weightKg, "weightKg");
        this.acquiredOn = Validation.requireNonNull(acquiredOn, "acquiredOn");
        if (weightHistory != null) {
            weightHistory.forEach(e -> this.weightHistory.add(Validation.requireNonNull(e, "weightEntry")));
        }
        if (healthRecords != null) {
            healthRecords.forEach(r -> this.healthRecords.add(Validation.requireNonNull(r, "healthRecord")));
        }
    }

    private static List<WeightEntry> initialHistory(LocalDate acquiredOn, double weightKg) {
        Validation.requireNonNull(acquiredOn, "acquiredOn");
        return List.of(new WeightEntry(acquiredOn, Validation.requirePositive(weightKg, "weightKg")));
    }

    /**
     * Records a weight. Non-positive weights are rejected. The current weight is updated when the entry is the
     * newest one (same date or later than every earlier entry).
     */
    public void logWeight(LocalDate date, double kg) {
        WeightEntry entry = new WeightEntry(date, kg);
        boolean newest = weightHistory.stream().noneMatch(e -> e.date().isAfter(date));
        weightHistory.add(entry);
        weightHistory.sort(Comparator.comparing(WeightEntry::date));
        if (newest) {
            this.weightKg = kg;
        }
    }

    public void addHealthRecord(HealthRecord record) {
        healthRecords.add(Validation.requireNonNull(record, "healthRecord"));
    }

    /** @return the care schedule (vaccines, deworming, breeding checks) of this kind of animal. */
    public abstract List<VaccineDose> vaccineSchedule();

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Validation.requireNonBlank(name, "name");
    }

    public Species getSpecies() {
        return species;
    }

    public Goal getGoal() {
        return goal;
    }

    public void setGoal(Goal goal) {
        this.goal = Validation.requireNonNull(goal, "goal");
    }

    public int getAgeMonths() {
        return ageMonths;
    }

    public void setAgeMonths(int ageMonths) {
        this.ageMonths = Validation.requireNonNegative(ageMonths, "ageMonths");
    }

    public double getWeightKg() {
        return weightKg;
    }

    public LocalDate getAcquiredOn() {
        return acquiredOn;
    }

    /** @return an unmodifiable copy of the weight history, oldest first. */
    public List<WeightEntry> getWeightHistory() {
        return List.copyOf(weightHistory);
    }

    /** @return an unmodifiable copy of the health records. */
    public List<HealthRecord> getHealthRecords() {
        return List.copyOf(healthRecords);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof Animal other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{id='" + id + "', species=" + species + ", goal=" + goal
                + ", ageMonths=" + ageMonths + ", weightKg=" + weightKg + "}";
    }
}

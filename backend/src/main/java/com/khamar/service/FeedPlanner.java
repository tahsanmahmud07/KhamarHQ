package com.khamar.service;

import com.khamar.domain.Animal;
import com.khamar.domain.enums.Species;
import com.khamar.exception.UnsupportedSpeciesException;
import com.khamar.feed.FeedPlan;
import com.khamar.feed.FeedStrategy;
import com.khamar.util.Validation;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Picks the {@link FeedStrategy} for an animal by its species (a map lookup, no {@code if/switch} on classes) and
 * returns its daily plan. Species without a strategy (for example SHEEP) are rejected.
 */
public final class FeedPlanner {

    private final Map<Species, FeedStrategy> strategies;

    public FeedPlanner(Map<Species, FeedStrategy> strategies) {
        Validation.requireNonNull(strategies, "strategies");
        this.strategies = strategies.isEmpty() ? new EnumMap<>(Species.class) : new EnumMap<>(strategies);
    }

    /** @throws UnsupportedSpeciesException if no strategy exists for the animal's species */
    public FeedPlan dailyPlan(Animal animal) {
        Validation.requireNonNull(animal, "animal");
        Species species = animal.getSpecies();
        FeedStrategy strategy = Optional.ofNullable(strategies.get(species))
                .filter(s -> species.isSupported())
                .orElseThrow(() -> new UnsupportedSpeciesException(species));
        return strategy.plan(animal);
    }
}

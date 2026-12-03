package com.khamar.config;

import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Species;
import com.khamar.exception.ConfigurationException;

import java.math.BigDecimal;
import java.util.List;

/**
 * Feed rules from {@code config/feed-rules.properties}: dry-matter intake (percent of body weight) per species
 * and goal, feed mix ratios per species, price per kg per feed, and the maximum realistic daily gain per species.
 * All supported species are validated when the rules are created (fail fast); mix ratios must add up to 1.
 */
public final class FeedRules {

    public static final String RESOURCE = "config/feed-rules.properties";
    private static final double RATIO_TOLERANCE = 0.001;

    private final AppConfig config;

    public FeedRules(AppConfig config) {
        this.config = config;
        validate();
    }

    /** Loads the default rules from the classpath. */
    public static FeedRules load() {
        return new FeedRules(AppConfig.load(RESOURCE));
    }

    private void validate() {
        for (Species species : Species.values()) {
            if (!species.isSupported()) {
                continue;
            }
            config.requireDouble(prefix(species) + "dmi-percent.default");
            maxDailyGainKg(species);
            double sum = 0;
            for (String feed : mix(species)) {
                sum += ratio(species, feed);
                pricePerKg(feed);
            }
            if (Math.abs(sum - 1.0) > RATIO_TOLERANCE) {
                throw new ConfigurationException("Feed mix ratios for " + species + " in " + RESOURCE
                        + " must add up to 1 but add up to " + sum);
            }
        }
    }

    private static String prefix(Species species) {
        return species.configKey() + ".";
    }

    /** @return dry-matter intake in percent of body weight; the goal-specific value or the species default. */
    public double dmiPercent(Species species, Goal goal) {
        String goalKey = prefix(species) + "dmi-percent." + goal.name();
        return config.find(goalKey).isPresent()
                ? config.requireDouble(goalKey)
                : config.requireDouble(prefix(species) + "dmi-percent.default");
    }

    /** @return ordered feed ids of the species' mix (for example {@code green-grass}). */
    public List<String> mix(Species species) {
        return config.requireList(prefix(species) + "mix");
    }

    /** @return the share (0..1) of the feed in the species' dry-matter intake. */
    public double ratio(Species species, String feedId) {
        return config.requireDouble(prefix(species) + "mix." + feedId + ".ratio");
    }

    /** @return the price per kg of a feed, in Taka. */
    public BigDecimal pricePerKg(String feedId) {
        return config.requireDecimal("price." + feedId);
    }

    /** @return the maximum realistic daily weight gain in kg for the species. */
    public double maxDailyGainKg(Species species) {
        return config.requireDouble(prefix(species) + "max-daily-gain-kg");
    }
}

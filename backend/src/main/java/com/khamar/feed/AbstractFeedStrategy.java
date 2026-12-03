package com.khamar.feed;

import com.khamar.config.FeedRules;
import com.khamar.domain.Animal;
import com.khamar.domain.enums.Species;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.util.Money;
import com.khamar.util.Validation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Shared algorithm of the configuration-driven feed strategies.
 * <pre>
 * dryMatterKg = weightKg x dmiPercent(species, goal) / 100
 * kgPerDay(feed) = round2(dryMatterKg x ratio(feed))
 * dailyCost = sum(kgPerDay x pricePerKg)                (scale 2, HALF_UP)
 * </pre>
 * Worked example: a 200 kg animal with 3 % intake eats 6 kg dry matter; with a mix of 0.5 grass at 5.00/kg and
 * 0.5 concentrate at 40.00/kg the plan is 3 kg + 3 kg and the daily cost is 3 x 5 + 3 x 40 = 135.00.
 */
public abstract class AbstractFeedStrategy implements FeedStrategy {

    private static final double PERCENT = 100.0;
    private static final int KG_SCALE = 2;

    private final FeedRules rules;

    protected AbstractFeedStrategy(FeedRules rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    /** @return the species this strategy is for. */
    protected abstract Species species();

    @Override
    public FeedPlan plan(Animal animal) {
        Validation.requireNonNull(animal, "animal");
        if (animal.getSpecies() != species()) {
            throw new InvalidInputException(MessageKeys.ERROR_SPECIES_MISMATCH, species().name(), animal.getSpecies().name());
        }
        double dryMatterKg = animal.getWeightKg() * rules.dmiPercent(species(), animal.getGoal()) / PERCENT;
        List<FeedItem> items = new ArrayList<>();
        BigDecimal cost = BigDecimal.ZERO;
        for (String feed : rules.mix(species())) {
            double kg = BigDecimal.valueOf(dryMatterKg * rules.ratio(species(), feed))
                    .setScale(KG_SCALE, RoundingMode.HALF_UP).doubleValue();
            items.add(new FeedItem(MessageKeys.FEED_PREFIX + feed, kg));
            cost = cost.add(BigDecimal.valueOf(kg).multiply(rules.pricePerKg(feed)));
        }
        return new FeedPlan(items, Money.of(cost));
    }
}

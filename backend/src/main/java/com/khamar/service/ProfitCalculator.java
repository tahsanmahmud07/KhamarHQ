package com.khamar.service;

import com.khamar.config.FeedRules;
import com.khamar.domain.enums.Species;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.util.Money;
import com.khamar.util.Validation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

/**
 * Pure financial formulas (no mutable state). Money uses scale 2 and HALF_UP. Negative inputs are rejected with
 * {@link InvalidInputException}. The only dependency is the read-only {@link FeedRules} (maximum daily gain per
 * species for {@link #fatteningTarget}).
 */
public final class ProfitCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final FeedRules feedRules;

    /** Uses the default feed rules from the classpath. */
    public ProfitCalculator() {
        this(FeedRules.load());
    }

    public ProfitCalculator(FeedRules feedRules) {
        this.feedRules = Objects.requireNonNull(feedRules, "feedRules");
    }

    /**
     * totalInvestment = purchase + shed + equipment + otherSetup.
     * <p>Example: 60000 + 20000 + 5000 + 3000 = 88000.00.
     */
    public BigDecimal totalInvestment(BigDecimal purchase, BigDecimal shed, BigDecimal equipment, BigDecimal otherSetup) {
        return Money.of(Validation.requireNonNegative(purchase, "purchase")
                .add(Validation.requireNonNegative(shed, "shed"))
                .add(Validation.requireNonNegative(equipment, "equipment"))
                .add(Validation.requireNonNegative(otherSetup, "otherSetup")));
    }

    /**
     * monthlyCost = feed + labor + medicine + other.
     * <p>Example: 6000 + 3000 + 500 + 500 = 10000.00.
     */
    public BigDecimal monthlyCost(BigDecimal feed, BigDecimal labor, BigDecimal medicine, BigDecimal other) {
        return Money.of(Validation.requireNonNegative(feed, "feed")
                .add(Validation.requireNonNegative(labor, "labor"))
                .add(Validation.requireNonNegative(medicine, "medicine"))
                .add(Validation.requireNonNegative(other, "other")));
    }

    /**
     * monthlyRevenue = expectedUnits x pricePerUnit.
     * <p>Example: 300 litres x 60.00 = 18000.00.
     */
    public BigDecimal monthlyRevenue(BigDecimal expectedUnits, BigDecimal pricePerUnit) {
        return Money.of(Validation.requireNonNegative(expectedUnits, "expectedUnits")
                .multiply(Validation.requireNonNegative(pricePerUnit, "pricePerUnit")));
    }

    /**
     * If {@code monthlyRevenue - monthlyCost <= 0} the investment is never recovered and the result is empty;
     * otherwise breakEvenMonths = ceil(totalInvestment / (monthlyRevenue - monthlyCost)).
     * <p>Example: 88000 / (18000 - 10000) = 11 months; 90000 / 8000 = 11.25, rounded up to 12 months.
     */
    public Optional<Integer> breakEvenMonths(BigDecimal totalInvestment, BigDecimal monthlyRevenue, BigDecimal monthlyCost) {
        Validation.requireNonNegative(totalInvestment, "totalInvestment");
        BigDecimal net = Validation.requireNonNegative(monthlyRevenue, "monthlyRevenue")
                .subtract(Validation.requireNonNegative(monthlyCost, "monthlyCost"));
        if (net.signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(totalInvestment.divide(net, 0, RoundingMode.CEILING).intValueExact());
    }

    /**
     * roiPercent = (totalRevenue - totalCost) / totalCost x 100, scale 2 (HALF_UP).
     * <p>Example: revenue 120000, cost 100000 gives 20.00; revenue 80000, cost 100000 gives -20.00.
     *
     * @throws InvalidInputException if {@code totalCost} is zero
     */
    public BigDecimal roiPercent(BigDecimal totalRevenue, BigDecimal totalCost) {
        Validation.requireNonNegative(totalRevenue, "totalRevenue");
        Validation.requireNonNegative(totalCost, "totalCost");
        if (totalCost.signum() == 0) {
            throw new InvalidInputException(MessageKeys.ERROR_ROI_ZERO_COST);
        }
        return totalRevenue.subtract(totalCost).multiply(HUNDRED).divide(totalCost, Money.SCALE, Money.ROUNDING);
    }

    /**
     * fatteningProfit = expectedSalePrice - purchaseCost - feedCostPerDay x days (QURBANI / BEEF). May be negative.
     * <p>Example: sale 95000, purchase 60000, feed 150.00/day for 120 days: 95000 - 60000 - 18000 = 17000.00.
     */
    public BigDecimal fatteningProfit(BigDecimal purchaseCost, BigDecimal feedCostPerDay, int days, BigDecimal expectedSalePrice) {
        Validation.requireNonNegative(days, "days");
        BigDecimal feedTotal = Validation.requireNonNegative(feedCostPerDay, "feedCostPerDay").multiply(BigDecimal.valueOf(days));
        return Money.of(Validation.requireNonNegative(expectedSalePrice, "expectedSalePrice")
                .subtract(Validation.requireNonNegative(purchaseCost, "purchaseCost"))
                .subtract(feedTotal));
    }

    /**
     * Weight target by date (used for QURBANI). daysLeft = days from {@code today} to {@code targetDate};
     * requiredDailyGainKg = (targetKg - currentKg) / daysLeft; realistic is false when the gain exceeds
     * {@code <species>.max-daily-gain-kg} from {@code config/feed-rules.properties}.
     * <p>Example: 250 kg to 310 kg in 100 days needs 0.6 kg/day; realistic if the configured maximum is at least 0.6.
     *
     * @throws InvalidInputException if {@code daysLeft <= 0} or {@code targetKg <= currentKg}
     */
    public FatteningTarget fatteningTarget(Species species, double currentKg, double targetKg, LocalDate today, LocalDate targetDate) {
        SpeciesSupport.requireSupported(species);
        Validation.requirePositive(currentKg, "currentKg");
        Validation.requirePositive(targetKg, "targetKg");
        Validation.requireNonNull(today, "today");
        Validation.requireNonNull(targetDate, "targetDate");
        long daysLeft = ChronoUnit.DAYS.between(today, targetDate);
        if (daysLeft <= 0) {
            throw new InvalidInputException(MessageKeys.ERROR_FATTENING_DAYS);
        }
        if (targetKg <= currentKg) {
            throw new InvalidInputException(MessageKeys.ERROR_FATTENING_TARGET);
        }
        double required = (targetKg - currentKg) / daysLeft;
        boolean realistic = required <= feedRules.maxDailyGainKg(species);
        return new FatteningTarget(Math.toIntExact(daysLeft), required, realistic);
    }
}

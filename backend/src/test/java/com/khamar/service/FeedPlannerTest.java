package com.khamar.service;

import com.khamar.config.FeedRules;
import com.khamar.domain.Cow;
import com.khamar.domain.Goat;
import com.khamar.domain.Sheep;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Species;
import com.khamar.exception.UnsupportedSpeciesException;
import com.khamar.feed.CowFeed;
import com.khamar.feed.FeedItem;
import com.khamar.feed.FeedPlan;
import com.khamar.feed.GoatFeed;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FeedPlannerTest {

    private final FeedRules rules = FeedRules.load();
    private final FeedPlanner planner = new FeedPlanner(Map.of(
            Species.COW, new CowFeed(rules),
            Species.GOAT, new GoatFeed(rules)
    ));

    @Test
    void cowAndGoatPlansVisiblyDifferEvenAtSameWeight() {
        LocalDate date = LocalDate.of(2026, 1, 1);
        Cow cow = new Cow("Lali", Goal.DAIRY, 24, 100.0, date);
        Goat goat = new Goat("Chagol", Goal.DAIRY, 12, 100.0, date);

        FeedPlan cowPlan = planner.dailyPlan(cow);
        FeedPlan goatPlan = planner.dailyPlan(goat);

        List<String> cowFeeds = cowPlan.items().stream().map(FeedItem::feedName).toList();
        List<String> goatFeeds = goatPlan.items().stream().map(FeedItem::feedName).toList();

        assertNotEquals(cowFeeds, goatFeeds);
        assertTrue(cowFeeds.contains("feed.straw"));
        assertTrue(goatFeeds.contains("feed.green-leaves"));
        assertNotEquals(cowPlan.dailyCost(), goatPlan.dailyCost());
    }

    @Test
    void cowDairyPlanMatchesFormula() {
        // 200 kg DAIRY cow: DMI = 3.0% -> 6.0 kg DM
        // green-grass: 0.50 -> 3.00 kg * 4.00 = 12.00
        // straw:       0.25 -> 1.50 kg * 8.00 = 12.00
        // concentrate: 0.25 -> 1.50 kg * 50.00 = 75.00
        // total = 99.00
        Cow cow = new Cow("Rani", Goal.DAIRY, 30, 200.0, LocalDate.of(2026, 1, 1));
        FeedPlan plan = planner.dailyPlan(cow);

        assertEquals(3, plan.items().size());
        assertEquals(3.0, plan.items().get(0).kgPerDay(), 1e-6);
        assertEquals(1.5, plan.items().get(1).kgPerDay(), 1e-6);
        assertEquals(1.5, plan.items().get(2).kgPerDay(), 1e-6);
        assertEquals(new BigDecimal("99.00"), plan.dailyCost());
    }

    @Test
    void sheepIsRejectedWithUnsupportedSpeciesException() {
        Sheep sheep = new Sheep("Bhera", Goal.BEEF, 12, 35.0, LocalDate.of(2026, 1, 1));
        UnsupportedSpeciesException ex = assertThrows(UnsupportedSpeciesException.class,
                () -> planner.dailyPlan(sheep));
        assertEquals(Species.SHEEP, ex.getSpecies());
    }
}

package com.khamar.config;

import com.khamar.domain.enums.Goal;
import com.khamar.i18n.MessageKeys;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Roadmap steps and minimum budgets per goal from {@code config/roadmap.properties}.
 * <pre>
 * DAIRY.min-budget=150000.00
 * DAIRY.steps=plan-budget,prepare-shed          (ordered)
 * DAIRY.plan-budget.day-offset=0
 * </pre>
 * Step text lives in the message bundles under {@code roadmap.step.<id>}.
 */
public final class RoadmapConfig {

    public static final String RESOURCE = "config/roadmap.properties";

    /** One roadmap step: its i18n key and the number of days after the start date when it is due. */
    public record RoadmapStep(String messageKey, int dayOffset) {
    }

    private final Map<Goal, BigDecimal> minBudgets = new EnumMap<>(Goal.class);
    private final Map<Goal, List<RoadmapStep>> steps = new EnumMap<>(Goal.class);

    public RoadmapConfig(AppConfig config) {
        for (Goal goal : Goal.values()) {
            minBudgets.put(goal, config.requireDecimal(goal.name() + ".min-budget"));
            List<RoadmapStep> list = new ArrayList<>();
            for (String id : config.requireList(goal.name() + ".steps")) {
                list.add(new RoadmapStep(MessageKeys.ROADMAP_STEP_PREFIX + id,
                        config.requireInt(goal.name() + "." + id + ".day-offset")));
            }
            steps.put(goal, List.copyOf(list));
        }
    }

    public static RoadmapConfig load() {
        return new RoadmapConfig(AppConfig.load(RESOURCE));
    }

    public BigDecimal minBudget(Goal goal) {
        return minBudgets.get(goal);
    }

    /** @return the ordered steps of the goal. */
    public List<RoadmapStep> steps(Goal goal) {
        return steps.get(goal);
    }
}

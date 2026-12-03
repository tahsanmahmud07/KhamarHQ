package com.khamar.service;

import com.khamar.ai.AIService;
import com.khamar.ai.PromptTemplates;
import com.khamar.config.RoadmapConfig;
import com.khamar.domain.Farm;
import com.khamar.domain.Task;
import com.khamar.domain.enums.Language;
import com.khamar.domain.enums.TaskType;
import com.khamar.exception.AIException;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.i18n.MessageSource;
import com.khamar.util.DoseFilter;
import com.khamar.util.Validation;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Builds a beginner roadmap for a farm's goal from {@code config/roadmap.properties} and adds it to the farm as
 * ROADMAP tasks through {@link TaskEngine}.
 */
public final class RoadmapService {

    private final Clock clock;
    private final ProfitCalculator profitCalculator;
    private final TaskEngine taskEngine;
    private final AIService aiService;
    private final RoadmapConfig config;
    private final MessageSource messages;

    public RoadmapService(Clock clock, ProfitCalculator profitCalculator, TaskEngine taskEngine, AIService aiService) {
        this(clock, profitCalculator, taskEngine, aiService, RoadmapConfig.load(), new MessageSource());
    }

    public RoadmapService(Clock clock, ProfitCalculator profitCalculator, TaskEngine taskEngine, AIService aiService,
                          RoadmapConfig config, MessageSource messages) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.profitCalculator = Objects.requireNonNull(profitCalculator, "profitCalculator");
        this.taskEngine = Objects.requireNonNull(taskEngine, "taskEngine");
        this.aiService = Objects.requireNonNull(aiService, "aiService");
        this.config = Objects.requireNonNull(config, "config");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    /** @return the calculator used for planning figures (shared with the roadmap UI). */
    public ProfitCalculator profitCalculator() {
        return profitCalculator;
    }

    /**
     * Creates one ROADMAP task per configured step of {@code farm.getGoal()}, due at {@code startDate + dayOffset}
     * ({@code startDate} defaults to today), and adds them to the farm (existing identical tasks are not duplicated).
     *
     * @return the tasks of the plan, in configured order
     * @throws InvalidInputException if the budget is below the configured minimum for the goal
     */
    public List<Task> buildPlan(Farm farm, BigDecimal budget, LocalDate startDate) {
        Validation.requireNonNull(farm, "farm");
        Validation.requireNonNegative(budget, "budget");
        BigDecimal minimum = config.minBudget(farm.getGoal());
        if (budget.compareTo(minimum) < 0) {
            throw new InvalidInputException(MessageKeys.ERROR_BUDGET_MIN, minimum.toPlainString());
        }
        LocalDate start = startDate == null ? LocalDate.now(clock) : startDate;
        List<Task> plan = new ArrayList<>();
        for (RoadmapConfig.RoadmapStep step : config.steps(farm.getGoal())) {
            plan.add(new Task(step.messageKey(), start.plusDays(step.dayOffset()), null, TaskType.ROADMAP));
        }
        taskEngine.addTasks(farm, plan);
        return farm.getTasks().stream()
                .filter(t -> plan.stream().anyMatch(t::sameWorkAs))
                .toList();
    }

    /**
     * Explains a roadmap step with AI; falls back to the stored (localized) step text when AI is unavailable or its
     * answer is unsafe.
     */
    public String explainStep(Task task, Language language) {
        Validation.requireNonNull(task, "task");
        Language lang = language == null ? Language.EN : language;
        String stepText = messages.has(lang, task.getTitle()) ? messages.get(lang, task.getTitle()) : task.getTitle();
        try {
            String answer = aiService.ask(PromptTemplates.roadmapStepPrompt(stepText, lang), lang);
            return DoseFilter.isSafe(answer) ? answer.trim() : stepText;
        } catch (AIException e) {
            return stepText;
        }
    }
}

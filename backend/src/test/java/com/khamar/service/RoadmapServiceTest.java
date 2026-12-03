package com.khamar.service;

import com.khamar.ai.AIService;
import com.khamar.ai.MockAIService;
import com.khamar.domain.Farm;
import com.khamar.domain.Task;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Language;
import com.khamar.domain.enums.TaskType;
import com.khamar.exception.AIException;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageSource;
import com.khamar.repository.InMemoryRepository;
import com.khamar.repository.Repository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoadmapServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-01T08:00:00Z"), ZoneOffset.UTC);

    @Test
    void buildsPlanAddsTasksAndRejectsLowBudget() {
        Repository<Farm> repo = new InMemoryRepository<>();
        TaskEngine taskEngine = new TaskEngine(CLOCK, repo);
        RoadmapService service = new RoadmapService(CLOCK, new ProfitCalculator(), taskEngine, new MockAIService());
        Farm farm = new Farm("u1", "Dairy One", Goal.DAIRY, new BigDecimal("200000"));

        // Below minimum (150000) rejected
        assertThrows(InvalidInputException.class,
                () -> service.buildPlan(farm, new BigDecimal("50000"), LocalDate.of(2026, 6, 1)));

        LocalDate start = LocalDate.of(2026, 6, 1);
        List<Task> tasks = service.buildPlan(farm, new BigDecimal("200000"), start);
        assertFalse(tasks.isEmpty());
        assertTrue(tasks.stream().allMatch(t -> t.getType() == TaskType.ROADMAP));
        assertEquals(start, tasks.get(0).getDueDate());
        assertEquals(tasks.size(), farm.getTasks().size());
        assertTrue(repo.findById(farm.getId()).isPresent());
    }

    @Test
    void explainStepFallsBackToLocalizedTextOnAiError() {
        AIService failingAi = (p, l) -> {
            throw new AIException("unavailable");
        };
        RoadmapService service = new RoadmapService(CLOCK, new ProfitCalculator(),
                new TaskEngine(CLOCK, new InMemoryRepository<>()), failingAi);
        Task task = new Task("roadmap.step.prepare-shed", LocalDate.of(2026, 6, 4), null, TaskType.ROADMAP);

        String explanation = service.explainStep(task, Language.BN);
        assertEquals(new MessageSource().get(Language.BN, "roadmap.step.prepare-shed"), explanation);
    }
}

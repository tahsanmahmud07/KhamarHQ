package com.khamar.service;

import com.khamar.domain.Cow;
import com.khamar.domain.Farm;
import com.khamar.domain.Sheep;
import com.khamar.domain.Task;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.TaskType;
import com.khamar.exception.InvalidInputException;
import com.khamar.exception.UnsupportedSpeciesException;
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

class TaskEngineTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 5, 10);
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-05-10T09:00:00Z"), ZoneOffset.UTC);

    @Test
    void weeklyOverdueAndDueRemindersUseFixedClock() {
        Repository<Farm> repo = new InMemoryRepository<>();
        TaskEngine engine = new TaskEngine(FIXED_CLOCK, repo);
        Farm farm = new Farm("user-1", "Green Farm", Goal.DAIRY, new BigDecimal("200000"));

        Task overdue = new Task("t.overdue", TODAY.minusDays(2), null, TaskType.OTHER);
        Task today = new Task("t.today", TODAY, null, TaskType.FEED);
        Task tomorrow = new Task("t.tomorrow", TODAY.plusDays(1), null, TaskType.WEIGH);
        Task day6 = new Task("t.day6", TODAY.plusDays(6), null, TaskType.VACCINE);
        Task day7 = new Task("t.day7", TODAY.plusDays(7), null, TaskType.OTHER);
        Task doneToday = new Task("t.done", TODAY, null, TaskType.OTHER);
        doneToday.markDone();

        engine.addTasks(farm, List.of(day7, day6, today, overdue, tomorrow, doneToday));

        List<Task> weekly = engine.weeklyTasks(farm);
        assertEquals(List.of("t.today", "t.tomorrow", "t.day6"),
                weekly.stream().map(Task::getTitle).toList());

        List<Task> overdueList = engine.overdueTasks(farm);
        assertEquals(List.of("t.overdue"), overdueList.stream().map(Task::getTitle).toList());

        List<Task> reminders = engine.dueReminders(farm);
        assertEquals(List.of("t.today", "t.tomorrow"), reminders.stream().map(Task::getTitle).toList());

        // Complete a task and verify it disappears from weekly and is saved
        engine.complete(farm, today.getId());
        assertTrue(today.isDone());
        assertEquals(List.of("t.tomorrow", "t.day6"),
                engine.weeklyTasks(farm).stream().map(Task::getTitle).toList());
        assertTrue(repo.findById(farm.getId()).isPresent());
    }

    @Test
    void generateAnimalTasksCreatesCareAndWeighTasksWithoutDuplicates() {
        Repository<Farm> repo = new InMemoryRepository<>();
        TaskEngine engine = new TaskEngine(FIXED_CLOCK, repo);
        Farm farm = new Farm("user-1", "Green Farm", Goal.DAIRY, new BigDecimal("200000"));
        Cow cow = new Cow("Lali", Goal.DAIRY, 3, 120.0, TODAY);
        farm.addAnimal(cow);

        engine.generateAnimalTasks(cow, farm);
        int countAfterFirst = farm.getTasks().size();
        assertTrue(countAfterFirst > 0);
        assertTrue(farm.getTasks().stream().anyMatch(t -> t.getType() == TaskType.VACCINE));
        assertTrue(farm.getTasks().stream().anyMatch(t -> t.getType() == TaskType.WEIGH));
        assertTrue(farm.getTasks().stream().allMatch(t -> cow.getId().equals(t.getAnimalId())));

        // Calling again must not create duplicates
        engine.generateAnimalTasks(cow, farm);
        assertEquals(countAfterFirst, farm.getTasks().size());
        assertTrue(repo.findById(farm.getId()).isPresent());
    }

    @Test
    void generateAnimalTasksRejectsSheepAndUnknownAnimal() {
        Repository<Farm> repo = new InMemoryRepository<>();
        TaskEngine engine = new TaskEngine(FIXED_CLOCK, repo);
        Farm farm = new Farm("user-1", "Green Farm", Goal.BEEF, new BigDecimal("150000"));

        Sheep sheep = new Sheep("Bhera", Goal.BEEF, 6, 25.0, TODAY);
        farm.addAnimal(sheep);
        assertThrows(UnsupportedSpeciesException.class, () -> engine.generateAnimalTasks(sheep, farm));

        Cow outsider = new Cow("Outsider", Goal.BEEF, 6, 150.0, TODAY);
        assertThrows(InvalidInputException.class, () -> engine.generateAnimalTasks(outsider, farm));
    }

    @Test
    void completeRejectsUnknownTaskId() {
        Repository<Farm> repo = new InMemoryRepository<>();
        TaskEngine engine = new TaskEngine(FIXED_CLOCK, repo);
        Farm farm = new Farm("user-1", "Green Farm", Goal.DAIRY, new BigDecimal("200000"));
        assertThrows(InvalidInputException.class, () -> engine.complete(farm, "no-such-task"));
    }
}

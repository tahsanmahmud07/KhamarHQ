package com.khamar.service;

import com.khamar.domain.Cow;
import com.khamar.domain.Farm;
import com.khamar.domain.Goat;
import com.khamar.domain.Task;
import com.khamar.domain.Transaction;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Species;
import com.khamar.domain.enums.TaskType;
import com.khamar.domain.enums.TransactionCategory;
import com.khamar.domain.enums.TransactionType;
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

class DashboardTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 7, 15);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-07-15T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void summarizesAnimalsTasksAndFinances() {
        Repository<Farm> repo = new InMemoryRepository<>();
        FinanceTracker finance = new FinanceTracker(repo);
        TaskEngine tasks = new TaskEngine(CLOCK, repo);
        Dashboard dashboard = new Dashboard(finance, tasks);

        Farm farm = new Farm("u1", "Mixed Farm", Goal.DAIRY, new BigDecimal("300000"));
        Cow cow = new Cow("Lali", Goal.DAIRY, 24, 280.0, TODAY.minusMonths(2));
        Goat goat = new Goat("Moti", Goal.GOAT_MEAT, 10, 20.0, TODAY.minusMonths(1));
        farm.addAnimal(cow);
        farm.addAnimal(goat);

        Task overdue = new Task("t.old", TODAY.minusDays(3), null, TaskType.OTHER);
        Task upcoming = new Task("t.new", TODAY.plusDays(2), null, TaskType.FEED);
        Task completed = new Task("t.done", TODAY.minusDays(1), null, TaskType.WEIGH);
        completed.markDone();
        tasks.addTasks(farm, List.of(overdue, upcoming, completed));

        finance.addTransaction(farm, new Transaction(
                new BigDecimal("10000"), TransactionType.EXPENSE, TransactionCategory.FEED, TODAY, null, null));
        finance.addTransaction(farm, new Transaction(
                new BigDecimal("25000"), TransactionType.INCOME, TransactionCategory.MILK_SALE, TODAY, cow.getId(), null));

        DashboardSummary summary = dashboard.summary(farm);
        assertEquals(1L, summary.animalsBySpecies().get(Species.COW));
        assertEquals(1L, summary.animalsBySpecies().get(Species.GOAT));
        assertEquals(2, summary.openTasks());
        assertEquals(1, summary.overdueTasks());
        assertEquals(new BigDecimal("10000.00"), summary.totalExpense());
        assertEquals(new BigDecimal("25000.00"), summary.totalIncome());
        assertEquals(new BigDecimal("15000.00"), summary.profit());
        assertEquals(1L, dashboard.completedTasks(farm));
    }
}

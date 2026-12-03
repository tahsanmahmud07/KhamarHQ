package com.khamar.service;

import com.khamar.domain.Cow;
import com.khamar.domain.Farm;
import com.khamar.domain.Transaction;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.TransactionCategory;
import com.khamar.domain.enums.TransactionType;
import com.khamar.exception.InvalidInputException;
import com.khamar.repository.InMemoryRepository;
import com.khamar.repository.Repository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FinanceTrackerTest {

    private static final LocalDate DATE = LocalDate.of(2026, 4, 1);

    @Test
    void tracksAnimalAndFarmProfitAndExpenseByCategory() {
        Repository<Farm> repo = new InMemoryRepository<>();
        FinanceTracker tracker = new FinanceTracker(repo);
        Farm farm = new Farm("u1", "My Farm", Goal.QURBANI, new BigDecimal("150000"));
        Cow cow = new Cow("Raja", Goal.QURBANI, 18, 220.0, DATE);
        farm.addAnimal(cow);

        tracker.addTransaction(farm, new Transaction(
                new BigDecimal("60000"), TransactionType.EXPENSE, TransactionCategory.PURCHASE, DATE, cow.getId(), "Bought cow"));
        tracker.addTransaction(farm, new Transaction(
                new BigDecimal("5000"), TransactionType.EXPENSE, TransactionCategory.FEED, DATE.plusDays(10), cow.getId(), "Feed"));
        tracker.addTransaction(farm, new Transaction(
                new BigDecimal("2000"), TransactionType.EXPENSE, TransactionCategory.FEED, DATE.plusDays(20), null, "General feed"));
        tracker.addTransaction(farm, new Transaction(
                new BigDecimal("3000"), TransactionType.EXPENSE, TransactionCategory.SHED, DATE, null, "Shed repair"));
        tracker.addTransaction(farm, new Transaction(
                new BigDecimal("80000"), TransactionType.INCOME, TransactionCategory.SALE, DATE.plusDays(60), cow.getId(), "Sold"));

        // Animal profit: 80000 - 60000 - 5000 = 15000.00
        assertEquals(new BigDecimal("15000.00"), tracker.profitForAnimal(farm, cow.getId()));
        // Farm profit: 80000 - (60000 + 5000 + 2000 + 3000) = 10000.00
        assertEquals(new BigDecimal("10000.00"), tracker.profitForFarm(farm));
        assertEquals(new BigDecimal("80000.00"), tracker.totalIncome(farm));
        assertEquals(new BigDecimal("70000.00"), tracker.totalExpense(farm));

        Map<TransactionCategory, BigDecimal> byCat = tracker.expenseByCategory(farm);
        assertEquals(new BigDecimal("60000.00"), byCat.get(TransactionCategory.PURCHASE));
        assertEquals(new BigDecimal("7000.00"), byCat.get(TransactionCategory.FEED));
        assertEquals(new BigDecimal("3000.00"), byCat.get(TransactionCategory.SHED));
        assertFalse(byCat.containsKey(TransactionCategory.SALE));

        // Saved in repository
        assertTrue(repo.findById(farm.getId()).isPresent());
        assertEquals(5, repo.findById(farm.getId()).orElseThrow().getTransactions().size());
    }

    @Test
    void rejectsUnknownAnimalAndMismatchedCategory() {
        FinanceTracker tracker = new FinanceTracker(new InMemoryRepository<>());
        Farm farm = new Farm("u1", "My Farm", Goal.DAIRY, new BigDecimal("150000"));

        Transaction badAnimal = new Transaction(
                new BigDecimal("1000"), TransactionType.EXPENSE, TransactionCategory.FEED, DATE, "unknown-animal", null);
        assertThrows(InvalidInputException.class, () -> tracker.addTransaction(farm, badAnimal));

        // Category/type mismatch rejected by Transaction constructor
        assertThrows(InvalidInputException.class, () -> new Transaction(
                new BigDecimal("1000"), TransactionType.INCOME, TransactionCategory.FEED, DATE, null, null));
        // Non-positive amount rejected
        assertThrows(InvalidInputException.class, () -> new Transaction(
                BigDecimal.ZERO, TransactionType.EXPENSE, TransactionCategory.FEED, DATE, null, null));
    }
}

package com.khamar.repository;

import com.khamar.domain.*;
import com.khamar.domain.enums.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryContractTest {

    @TempDir
    Path tempDir;

    @Test
    void inMemoryRepositoryObeysContract() {
        verifyContract(new InMemoryRepository<>());
    }

    @Test
    void fileRepositoryObeysContractAndRoundTripsPolymorphicFarmGraph() {
        Path file = tempDir.resolve("farms.json");
        verifyContract(new FileRepository<>(file, Farm.class));
    }

    @Test
    void databaseRepositoryThrowsUnsupportedOperationException() {
        Repository<Farm> db = new DatabaseRepository<>();
        Farm farm = new Farm("u1", "Stub Farm", Goal.DAIRY, new BigDecimal("100000"));
        assertEquals("Planned: database support",
                assertThrows(UnsupportedOperationException.class, () -> db.save(farm)).getMessage());
        assertEquals("Planned: database support",
                assertThrows(UnsupportedOperationException.class, () -> db.findById(farm.getId())).getMessage());
        assertEquals("Planned: database support",
                assertThrows(UnsupportedOperationException.class, db::findAll).getMessage());
        assertEquals("Planned: database support",
                assertThrows(UnsupportedOperationException.class, () -> db.delete(farm.getId())).getMessage());
    }

    private void verifyContract(Repository<Farm> repo) {
        LocalDate date = LocalDate.of(2026, 2, 15);
        Farm farm = new Farm("owner-1", "Khamar One", Goal.DAIRY, new BigDecimal("250000.00"));

        Cow cow = new Cow("Lali", Goal.DAIRY, 24, 300.0, date);
        cow.logWeight(date.plusDays(14), 312.5);
        cow.addHealthRecord(new HealthRecord("fever", date.plusDays(5), Severity.MODERATE, "Monitored"));

        Goat goat = new Goat("Moti", Goal.GOAT_MEAT, 10, 22.0, date);
        Sheep sheep = new Sheep("Bhera", Goal.BEEF, 8, 25.0, date);

        farm.addAnimal(cow);
        farm.addAnimal(goat);
        farm.addAnimal(sheep);
        farm.addTask(new Task("roadmap.step.prepare-shed", date.plusDays(3), null, TaskType.ROADMAP));
        farm.addTransaction(new Transaction(
                new BigDecimal("12000.50"), TransactionType.INCOME, TransactionCategory.MILK_SALE, date, cow.getId(), "Milk"));

        // Save and findById
        repo.save(farm);
        Optional<Farm> loadedOpt = repo.findById(farm.getId());
        assertTrue(loadedOpt.isPresent());
        Farm loaded = loadedOpt.get();
        assertEquals(farm.getId(), loaded.getId());
        assertEquals("Khamar One", loaded.getName());
        assertEquals(new BigDecimal("250000.00"), loaded.getBudget());
        assertEquals(3, loaded.getAnimals().size());
        assertInstanceOf(Cow.class, loaded.findAnimal(cow.getId()).orElseThrow());
        assertInstanceOf(Goat.class, loaded.findAnimal(goat.getId()).orElseThrow());
        assertInstanceOf(Sheep.class, loaded.findAnimal(sheep.getId()).orElseThrow());

        Cow loadedCow = (Cow) loaded.findAnimal(cow.getId()).orElseThrow();
        assertEquals(312.5, loadedCow.getWeightKg(), 1e-6);
        assertEquals(2, loadedCow.getWeightHistory().size());
        assertEquals(1, loadedCow.getHealthRecords().size());
        assertEquals(1, loaded.getTasks().size());
        assertEquals(1, loaded.getTransactions().size());
        assertEquals(new BigDecimal("12000.50"), loaded.totalProfit());

        // Update via save
        loaded.setName("Khamar Updated");
        repo.save(loaded);
        assertEquals("Khamar Updated", repo.findById(farm.getId()).orElseThrow().getName());

        // findAll
        Farm second = new Farm("owner-2", "Khamar Two", Goal.QURBANI, new BigDecimal("100000.00"));
        repo.save(second);
        List<Farm> all = repo.findAll();
        assertEquals(2, all.size());

        // delete
        repo.delete(farm.getId());
        assertTrue(repo.findById(farm.getId()).isEmpty());
        assertEquals(1, repo.findAll().size());

        // delete unknown id is a no-op
        assertDoesNotThrow(() -> repo.delete("non-existent-id"));
    }
}

package com.khamar.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.TransactionType;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.util.Ids;
import com.khamar.util.Money;
import com.khamar.util.Validation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The farm aggregate: it owns its animals, tasks and transactions and is persisted as one unit through
 * {@code Repository<Farm>}.
 */
public final class Farm implements Identifiable {

    private final String id;
    private final String ownerId;
    private String name;
    private Goal goal;
    private BigDecimal budget;
    private final List<Animal> animals = new ArrayList<>();
    private final List<Task> tasks = new ArrayList<>();
    private final List<Transaction> transactions = new ArrayList<>();

    public Farm(String ownerId, String name, Goal goal, BigDecimal budget) {
        this(Ids.newId(), ownerId, name, goal, budget, List.of(), List.of(), List.of());
    }

    @JsonCreator
    Farm(@JsonProperty("id") String id,
         @JsonProperty("ownerId") String ownerId,
         @JsonProperty("name") String name,
         @JsonProperty("goal") Goal goal,
         @JsonProperty("budget") BigDecimal budget,
         @JsonProperty("animals") List<Animal> animals,
         @JsonProperty("tasks") List<Task> tasks,
         @JsonProperty("transactions") List<Transaction> transactions) {
        this.id = Validation.requireNonBlank(id, "id");
        this.ownerId = Validation.requireNonBlank(ownerId, "ownerId");
        this.name = Validation.requireNonBlank(name, "name");
        this.goal = Validation.requireNonNull(goal, "goal");
        this.budget = Validation.requireNonNegativeMoney(budget, "budget");
        if (animals != null) {
            animals.forEach(this::addAnimal);
        }
        if (tasks != null) {
            tasks.forEach(this::addTask);
        }
        if (transactions != null) {
            transactions.forEach(this::addTransaction);
        }
    }

    /** Adds an animal; an animal with the same id must not already exist. */
    public void addAnimal(Animal animal) {
        Validation.requireNonNull(animal, "animal");
        if (findAnimal(animal.getId()).isPresent()) {
            throw new InvalidInputException(MessageKeys.ERROR_ANIMAL_DUPLICATE, animal.getId());
        }
        animals.add(animal);
    }

    /** @return {@code true} if an animal was removed. */
    public boolean removeAnimal(String id) {
        return id != null && animals.removeIf(a -> a.getId().equals(id));
    }

    public Optional<Animal> findAnimal(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return animals.stream().filter(a -> a.getId().equals(id)).findFirst();
    }

    /** @return an unmodifiable copy of the animals. */
    public List<Animal> getAnimals() {
        return List.copyOf(animals);
    }

    public void addTask(Task task) {
        tasks.add(Validation.requireNonNull(task, "task"));
    }

    /** Removes all open (not-yet-done) tasks of the given type (used when rebuilding a roadmap). */
    public void removeOpenTasksOfType(com.khamar.domain.enums.TaskType type) {
        Validation.requireNonNull(type, "type");
        tasks.removeIf(t -> !t.isDone() && t.getType() == type);
    }

    public Optional<Task> findTask(String taskId) {
        if (taskId == null) {
            return Optional.empty();
        }
        return tasks.stream().filter(t -> t.getId().equals(taskId)).findFirst();
    }

    /** @return an unmodifiable copy of the tasks. */
    public List<Task> getTasks() {
        return List.copyOf(tasks);
    }

    public void addTransaction(Transaction transaction) {
        transactions.add(Validation.requireNonNull(transaction, "transaction"));
    }

    /** @return an unmodifiable copy of the transactions. */
    public List<Transaction> getTransactions() {
        return List.copyOf(transactions);
    }

    /** @return the sum of all INCOME transactions. */
    public BigDecimal totalIncome() {
        return sumOf(TransactionType.INCOME);
    }

    /** @return the sum of all EXPENSE transactions. */
    public BigDecimal totalExpense() {
        return sumOf(TransactionType.EXPENSE);
    }

    /**
     * Profit = sum of INCOME minus sum of EXPENSE.
     * <p>Example: income 5000.00, expenses 1200.00 and 300.00 gives {@code 3500.00}.
     */
    public BigDecimal totalProfit() {
        return Money.of(totalIncome().subtract(totalExpense()));
    }

    private BigDecimal sumOf(TransactionType type) {
        return Money.of(transactions.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Override
    public String getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Validation.requireNonBlank(name, "name");
    }

    public Goal getGoal() {
        return goal;
    }

    public void setGoal(Goal goal) {
        this.goal = Validation.requireNonNull(goal, "goal");
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public void setBudget(BigDecimal budget) {
        this.budget = Validation.requireNonNegativeMoney(budget, "budget");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof Farm other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Farm{id='" + id + "', goal=" + goal + ", budget=" + budget + ", animals=" + animals.size()
                + ", tasks=" + tasks.size() + ", transactions=" + transactions.size() + "}";
    }
}

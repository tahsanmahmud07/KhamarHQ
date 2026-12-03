package com.khamar.service;

import com.khamar.domain.Farm;
import com.khamar.domain.Transaction;
import com.khamar.domain.enums.TransactionCategory;
import com.khamar.domain.enums.TransactionType;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.repository.Repository;
import com.khamar.util.Money;
import com.khamar.util.Validation;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Income and expense tracking for a farm. Changes are saved through {@code Repository<Farm>}. */
public final class FinanceTracker {

    private final Repository<Farm> farms;

    public FinanceTracker(Repository<Farm> farms) {
        this.farms = Objects.requireNonNull(farms, "farms");
    }

    /**
     * Validates the transaction (the referenced animal, if any, must belong to the farm), adds it and saves the farm.
     *
     * @return the added transaction
     */
    public Transaction addTransaction(Farm farm, Transaction transaction) {
        Validation.requireNonNull(farm, "farm");
        Validation.requireNonNull(transaction, "transaction");
        if (transaction.getAnimalId() != null && farm.findAnimal(transaction.getAnimalId()).isEmpty()) {
            throw new InvalidInputException(MessageKeys.ERROR_ANIMAL_NOT_FOUND, transaction.getAnimalId());
        }
        farm.addTransaction(transaction);
        farms.save(farm);
        return transaction;
    }

    /**
     * Income minus expense of the transactions linked to one animal.
     * <p>Example: purchase 60000.00 (expense), feed 5000.00 (expense), sale 80000.00 (income) gives 15000.00.
     */
    public BigDecimal profitForAnimal(Farm farm, String animalId) {
        Validation.requireNonNull(farm, "farm");
        Validation.requireNonBlank(animalId, "animalId");
        return Money.of(farm.getTransactions().stream()
                .filter(t -> animalId.equals(t.getAnimalId()))
                .map(Transaction::signedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    /** @return {@link Farm#totalProfit()}. */
    public BigDecimal profitForFarm(Farm farm) {
        Validation.requireNonNull(farm, "farm");
        return farm.totalProfit();
    }

    public BigDecimal totalIncome(Farm farm) {
        Validation.requireNonNull(farm, "farm");
        return farm.totalIncome();
    }

    public BigDecimal totalExpense(Farm farm) {
        Validation.requireNonNull(farm, "farm");
        return farm.totalExpense();
    }

    /** @return expense totals per category (only categories with expenses, in enum order, unmodifiable). */
    public Map<TransactionCategory, BigDecimal> expenseByCategory(Farm farm) {
        Validation.requireNonNull(farm, "farm");
        Map<TransactionCategory, BigDecimal> result = new EnumMap<>(TransactionCategory.class);
        farm.getTransactions().stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .forEach(t -> result.merge(t.getCategory(), t.getAmount(), BigDecimal::add));
        result.replaceAll((category, amount) -> Money.of(amount));
        return Collections.unmodifiableMap(result);
    }
}

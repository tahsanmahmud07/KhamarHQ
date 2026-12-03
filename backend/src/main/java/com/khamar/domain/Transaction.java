package com.khamar.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.khamar.domain.enums.TransactionCategory;
import com.khamar.domain.enums.TransactionType;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.util.Ids;
import com.khamar.util.Validation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * An immutable money movement. {@code amount} is greater than zero (scale 2, HALF_UP); the direction is given by
 * {@code type}. The category must allow the type (for example SALE is always INCOME).
 */
public final class Transaction implements Identifiable {

    private final String id;
    private final BigDecimal amount;
    private final TransactionType type;
    private final TransactionCategory category;
    private final LocalDate date;
    private final String animalId;
    private final String note;

    public Transaction(BigDecimal amount, TransactionType type, TransactionCategory category, LocalDate date,
                       String animalId, String note) {
        this(Ids.newId(), amount, type, category, date, animalId, note);
    }

    @JsonCreator
    Transaction(@JsonProperty("id") String id,
                @JsonProperty("amount") BigDecimal amount,
                @JsonProperty("type") TransactionType type,
                @JsonProperty("category") TransactionCategory category,
                @JsonProperty("date") LocalDate date,
                @JsonProperty("animalId") String animalId,
                @JsonProperty("note") String note) {
        this.id = Validation.requireNonBlank(id, "id");
        this.amount = Validation.requirePositiveMoney(amount, "amount");
        this.type = Validation.requireNonNull(type, "type");
        this.category = Validation.requireNonNull(category, "category");
        if (!category.allows(type)) {
            throw new InvalidInputException(MessageKeys.ERROR_CATEGORY_MISMATCH, category.name(), type.name());
        }
        this.date = Validation.requireNonNull(date, "date");
        this.animalId = Validation.trimToNull(animalId);
        this.note = Validation.trimToNull(note);
    }

    /** @return {@code +amount} for income and {@code -amount} for expenses. */
    public BigDecimal signedAmount() {
        return type == TransactionType.INCOME ? amount : amount.negate();
    }

    @Override
    public String getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public TransactionType getType() {
        return type;
    }

    public TransactionCategory getCategory() {
        return category;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getAnimalId() {
        return animalId;
    }

    public String getNote() {
        return note;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof Transaction other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Transaction{id='" + id + "', amount=" + amount + ", type=" + type + ", category=" + category
                + ", date=" + date + ", animalId=" + animalId + "}";
    }
}

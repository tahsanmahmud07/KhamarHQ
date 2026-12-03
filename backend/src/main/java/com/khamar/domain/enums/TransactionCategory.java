package com.khamar.domain.enums;

import java.util.EnumSet;
import java.util.Set;

/** Category of a transaction. Each category declares which {@link TransactionType}s it may be used with. */
public enum TransactionCategory {
    PURCHASE(EnumSet.of(TransactionType.EXPENSE)),
    FEED(EnumSet.of(TransactionType.EXPENSE)),
    MEDICINE(EnumSet.of(TransactionType.EXPENSE)),
    VACCINE(EnumSet.of(TransactionType.EXPENSE)),
    LABOR(EnumSet.of(TransactionType.EXPENSE)),
    SHED(EnumSet.of(TransactionType.EXPENSE)),
    EQUIPMENT(EnumSet.of(TransactionType.EXPENSE)),
    SALE(EnumSet.of(TransactionType.INCOME)),
    MILK_SALE(EnumSet.of(TransactionType.INCOME)),
    OTHER(EnumSet.of(TransactionType.EXPENSE, TransactionType.INCOME));

    private final Set<TransactionType> allowedTypes;

    TransactionCategory(Set<TransactionType> allowedTypes) {
        this.allowedTypes = allowedTypes;
    }

    /** @return {@code true} if this category may be used with the given transaction type. */
    public boolean allows(TransactionType type) {
        return type != null && allowedTypes.contains(type);
    }
}

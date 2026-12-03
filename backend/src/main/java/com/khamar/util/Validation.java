package com.khamar.util;

import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;

import java.math.BigDecimal;

/** Small validation helpers that throw {@link InvalidInputException} with i18n keys. */
public final class Validation {

    private Validation() {
    }

    public static <T> T requireNonNull(T value, String field) {
        if (value == null) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, field);
        }
        return value;
    }

    /** @return the trimmed value. */
    public static String requireNonBlank(String value, String field) {
        if (value == null) {
            throw new InvalidInputException(MessageKeys.ERROR_REQUIRED, field);
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidInputException(MessageKeys.ERROR_BLANK, field);
        }
        return trimmed;
    }

    /** @return {@code null} for null/blank input, otherwise the trimmed value. */
    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static double requirePositive(double value, String field) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value <= 0) {
            throw new InvalidInputException(MessageKeys.ERROR_POSITIVE, field);
        }
        return value;
    }

    public static int requireNonNegative(int value, String field) {
        if (value < 0) {
            throw new InvalidInputException(MessageKeys.ERROR_NON_NEGATIVE, field);
        }
        return value;
    }

    /** @return the value (not rescaled). */
    public static BigDecimal requireNonNegative(BigDecimal value, String field) {
        requireNonNull(value, field);
        if (value.signum() < 0) {
            throw new InvalidInputException(MessageKeys.ERROR_NON_NEGATIVE, field);
        }
        return value;
    }

    /** @return the value as money (scale 2). */
    public static BigDecimal requireNonNegativeMoney(BigDecimal value, String field) {
        return Money.of(requireNonNegative(value, field));
    }

    /** @return the value as money (scale 2); must be greater than zero after rounding. */
    public static BigDecimal requirePositiveMoney(BigDecimal value, String field) {
        requireNonNull(value, field);
        BigDecimal money = Money.of(value);
        if (money.signum() <= 0) {
            throw new InvalidInputException(MessageKeys.ERROR_POSITIVE, field);
        }
        return money;
    }
}

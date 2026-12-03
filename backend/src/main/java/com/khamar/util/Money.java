package com.khamar.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money helpers: every amount uses scale 2 and {@link RoundingMode#HALF_UP}. */
public final class Money {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);

    private Money() {
    }

    /** @return the value with scale 2 (HALF_UP); {@code null} stays {@code null}. */
    public static BigDecimal of(BigDecimal value) {
        return value == null ? null : value.setScale(SCALE, ROUNDING);
    }

    /** @return the parsed value with scale 2 (HALF_UP). */
    public static BigDecimal of(String value) {
        return of(new BigDecimal(value.trim()));
    }
}

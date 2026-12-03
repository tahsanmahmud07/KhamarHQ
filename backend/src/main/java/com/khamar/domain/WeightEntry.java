package com.khamar.domain;

import com.khamar.util.Validation;

import java.time.LocalDate;

/** An immutable weight measurement. */
public record WeightEntry(LocalDate date, double kg) {

    public WeightEntry {
        Validation.requireNonNull(date, "date");
        Validation.requirePositive(kg, "kg");
    }
}

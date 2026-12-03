package com.khamar.domain;

import com.khamar.domain.enums.Severity;
import com.khamar.util.Validation;

import java.time.LocalDate;

/** An immutable health observation for an animal. {@code note} may be {@code null}. */
public record HealthRecord(String symptom, LocalDate date, Severity severity, String note) {

    public HealthRecord {
        symptom = Validation.requireNonBlank(symptom, "symptom");
        Validation.requireNonNull(date, "date");
        Validation.requireNonNull(severity, "severity");
        note = Validation.trimToNull(note);
    }
}

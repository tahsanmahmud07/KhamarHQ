package com.khamar.domain;

import com.khamar.domain.enums.DoseType;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.util.Validation;

/**
 * One entry of an animal's care schedule (vaccine, deworming or breeding check).
 * {@code vaccineName} is an i18n key (for example {@code vaccine.fmd}); {@code repeatEveryMonths} is
 * {@code null} for a one-time dose.
 */
public record VaccineDose(String vaccineName, DoseType type, int dueAtAgeMonths, Integer repeatEveryMonths) {

    public VaccineDose {
        vaccineName = Validation.requireNonBlank(vaccineName, "vaccineName");
        Validation.requireNonNull(type, "type");
        Validation.requireNonNegative(dueAtAgeMonths, "dueAtAgeMonths");
        if (repeatEveryMonths != null && repeatEveryMonths <= 0) {
            throw new InvalidInputException(MessageKeys.ERROR_POSITIVE, "repeatEveryMonths");
        }
    }
}

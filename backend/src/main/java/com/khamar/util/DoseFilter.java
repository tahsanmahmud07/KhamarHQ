package com.khamar.util;

import java.util.regex.Pattern;

/**
 * Safety filter for generated text: detects medicine doses (a number followed by a unit such as mg or ml),
 * injection instructions and prescription wording. Text that fails the check must not be shown to farmers.
 */
public final class DoseFilter {

    /** A number (ASCII or Bangla digits) followed by a dose unit, e.g. "10 ml", "2.5mg", "৫ মিলি". */
    public static final Pattern DOSE_PATTERN = Pattern.compile(
            "[0-9০-৯]+(?:[.,][0-9০-৯]+)?\\s*(?:mg|ml|mcg|µg|cc|iu|units?|g/kg|mg/kg|ml/kg|মিলি|মিগ্রা|এমএল|এমজি|সিসি)(?![\\p{L}])",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final Pattern UNSAFE_WORDS = Pattern.compile(
            "\\b(?:inject\\w*|prescri\\w*|dosage|doses?)\\b|ইনজেকশন|ইঞ্জেকশন|ডোজ|প্রেসক্রিপশন",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private DoseFilter() {
    }

    /** @return {@code true} if the text contains a dose pattern. */
    public static boolean containsDose(String text) {
        return text != null && DOSE_PATTERN.matcher(text).find();
    }

    /** @return {@code true} if the text is non-blank and contains neither doses nor injection/prescription wording. */
    public static boolean isSafe(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return !containsDose(text) && !UNSAFE_WORDS.matcher(text).find();
    }
}

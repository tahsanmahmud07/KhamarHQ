package com.khamar.service;

import com.khamar.domain.enums.Severity;

import java.util.List;

/**
 * Localized, rule-based health guidance. {@code aiExplanation} is {@code null} when AI was unavailable or its answer
 * failed the safety filter. {@code disclaimer} is always present.
 */
public record HealthAdvice(List<String> matchedSymptoms,
                           List<String> possibleIssues,
                           List<String> firstAidSteps,
                           Severity severity,
                           boolean callVetNow,
                           String vetContactHint,
                           String aiExplanation,
                           String disclaimer) {

    public HealthAdvice {
        matchedSymptoms = List.copyOf(matchedSymptoms);
        possibleIssues = List.copyOf(possibleIssues);
        firstAidSteps = List.copyOf(firstAidSteps);
    }

    /** @return every text of the advice joined with new lines (for display and safety checks). */
    public String fullText() {
        StringBuilder sb = new StringBuilder();
        matchedSymptoms.forEach(s -> sb.append(s).append('\n'));
        possibleIssues.forEach(s -> sb.append(s).append('\n'));
        firstAidSteps.forEach(s -> sb.append(s).append('\n'));
        sb.append(vetContactHint).append('\n');
        if (aiExplanation != null) {
            sb.append(aiExplanation).append('\n');
        }
        sb.append(disclaimer);
        return sb.toString();
    }
}

package com.khamar.service;

import com.khamar.ai.AIService;
import com.khamar.ai.PromptTemplates;
import com.khamar.config.HealthRules;
import com.khamar.config.VetContacts;
import com.khamar.domain.enums.Language;
import com.khamar.domain.enums.Severity;
import com.khamar.domain.enums.Species;
import com.khamar.exception.AIException;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.i18n.MessageSource;
import com.khamar.util.DoseFilter;
import com.khamar.util.Validation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Rule-based health guidance first, AI explanation second.
 * <p>
 * Symptoms are matched against {@code config/health-rules.properties}. The result never contains medicine names
 * with doses, injection instructions or prescriptions: rule texts contain none, and an AI answer that fails
 * {@link DoseFilter#isSafe(String)} is dropped. The localized disclaimer is always included.
 */
public final class HealthGuide {

    private final AIService aiService;
    private final HealthRules rules;
    private final VetContacts vetContacts;
    private final MessageSource messages;

    public HealthGuide(AIService aiService) {
        this(aiService, HealthRules.load(), VetContacts.load(), new MessageSource());
    }

    public HealthGuide(AIService aiService, HealthRules rules, VetContacts vetContacts, MessageSource messages) {
        this.aiService = Objects.requireNonNull(aiService, "aiService");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.vetContacts = Objects.requireNonNull(vetContacts, "vetContacts");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    /**
     * @param symptoms symptom keys as offered for the species (for example {@code fever}); unknown keys are ignored
     * @throws InvalidInputException if the list is empty
     * @throws com.khamar.exception.UnsupportedSpeciesException for unsupported species
     */
    public HealthAdvice suggest(Species species, List<String> symptoms, Language language) {
        SpeciesSupport.requireSupported(species);
        Validation.requireNonNull(symptoms, "symptoms");
        Language lang = language == null ? Language.EN : language;
        List<String> offered = rules.symptomsFor(species);
        Set<String> given = new LinkedHashSet<>();
        for (String symptom : symptoms) {
            if (symptom != null && !symptom.isBlank()) {
                given.add(symptom.trim().toLowerCase(Locale.ROOT));
            }
        }
        if (given.isEmpty()) {
            throw new InvalidInputException(MessageKeys.ERROR_SYMPTOMS_EMPTY);
        }

        List<String> matched = given.stream().filter(offered::contains).toList();
        Severity severity = Severity.MILD;
        boolean redFlag = false;
        Set<String> issueKeys = new LinkedHashSet<>();
        Set<String> firstAidKeys = new LinkedHashSet<>();
        for (String symptom : matched) {
            HealthRules.SymptomRule rule = rules.rule(symptom);
            if (rule.severity().compareTo(severity) > 0) {
                severity = rule.severity();
            }
            redFlag |= rules.isRedFlag(symptom);
            rule.issues().forEach(i -> issueKeys.add(MessageKeys.ISSUE_PREFIX + i));
            rule.firstAid().forEach(f -> firstAidKeys.add(MessageKeys.FIRST_AID_PREFIX + f));
        }
        if (matched.isEmpty()) {
            issueKeys.add(MessageKeys.ISSUE_UNKNOWN);
            firstAidKeys.add(MessageKeys.FIRST_AID_OBSERVE);
        }
        boolean callVetNow = redFlag || severity == Severity.EMERGENCY;

        List<String> steps = new ArrayList<>();
        if (callVetNow) {
            steps.add(MessageKeys.FIRST_AID_CALL_VET);
        }
        steps.addAll(firstAidKeys);
        steps.add(MessageKeys.FIRST_AID_NO_SELF_MEDICATION);

        List<String> symptomLabels = localize(lang, matched.stream().map(s -> MessageKeys.SYMPTOM_PREFIX + s).toList());
        String aiText = askAi(species, symptomLabels, severity, lang);

        return new HealthAdvice(
                symptomLabels,
                localize(lang, new ArrayList<>(issueKeys)),
                localize(lang, steps),
                severity,
                callVetNow,
                messages.get(lang, vetContacts.hintKey(), vetContacts.helpline()),
                aiText,
                messages.get(lang, MessageKeys.HEALTH_DISCLAIMER));
    }

    private String askAi(Species species, List<String> symptomLabels, Severity severity, Language lang) {
        if (symptomLabels.isEmpty()) {
            return null;
        }
        try {
            String answer = aiService.ask(PromptTemplates.healthPrompt(species, symptomLabels, severity, lang), lang);
            return DoseFilter.isSafe(answer) ? answer.trim() : null;
        } catch (AIException e) {
            return null;
        }
    }

    private List<String> localize(Language lang, List<String> keys) {
        return keys.stream().map(k -> messages.get(lang, k)).toList();
    }
}

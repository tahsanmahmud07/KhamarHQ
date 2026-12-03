package com.khamar.ai;

import com.khamar.domain.Animal;
import com.khamar.domain.Farm;
import com.khamar.domain.enums.Language;
import com.khamar.domain.enums.Severity;
import com.khamar.domain.enums.Species;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Builds the prompts sent to an {@link AIService}. These texts go to the model only (never directly to the user).
 * Every prompt starts with the fixed {@link #systemInstruction(Language)}, which contains
 * {@code Respond in <language>} and forbids dosages, prescriptions and diagnoses.
 */
public final class PromptTemplates {

    private static final String SEPARATOR = "\n\n";

    private PromptTemplates() {
    }

    /** @return the language name used in {@code Respond in ...}. */
    public static String languageName(Language language) {
        return language == Language.BN ? "Bangla" : "English";
    }

    /** @return the fixed system instruction for the given answer language. */
    public static String systemInstruction(Language language) {
        return "You are a helpful assistant for beginner cow and goat farmers in Bangladesh. "
                + "Respond in " + languageName(language) + ". "
                + "Give only general, practical husbandry guidance in simple words. "
                + "Never name medicines with doses, never give injection instructions or prescriptions, "
                + "and never state a diagnosis. "
                + "If an animal may be sick, tell the farmer to contact a veterinarian.";
    }

    /** @return the system instruction followed by the body. */
    public static String withSystemInstruction(String body, Language language) {
        return systemInstruction(language) + SEPARATOR + body;
    }

    /** @return the prompt without a leading system instruction (used when the instruction is sent separately). */
    public static String stripSystemInstruction(String prompt, Language language) {
        String prefix = systemInstruction(language) + SEPARATOR;
        return prompt.startsWith(prefix) ? prompt.substring(prefix.length()) : prompt;
    }

    /** Prompt asking for a short general explanation of observed symptoms. */
    public static String healthPrompt(Species species, List<String> symptomLabels, Severity severity, Language language) {
        String body = "A farmer observes these signs in a " + species.name().toLowerCase(Locale.ROOT) + ": "
                + String.join(", ", symptomLabels) + ". Rule-based severity: " + severity.name() + ". "
                + "In three or four short sentences, explain in general terms what the farmer should watch "
                + "and how to keep the animal comfortable until a veterinarian sees it.";
        return withSystemInstruction(body, language);
    }

    /**
     * Anonymous farm context: goal, species counts, and age/weight/goal per animal. Never contains names, ids,
     * phone numbers or e-mail addresses.
     */
    public static String farmContext(Farm farm) {
        Map<Species, Long> counts = new EnumMap<>(Species.class);
        for (Animal animal : farm.getAnimals()) {
            counts.merge(animal.getSpecies(), 1L, Long::sum);
        }
        String countText = counts.isEmpty()
                ? "none"
                : counts.entrySet().stream()
                        .map(e -> e.getKey().name() + ": " + e.getValue())
                        .collect(Collectors.joining(", "));
        String details = farm.getAnimals().stream()
                .map(a -> String.format(Locale.ROOT, "%s, %d months, %.1f kg, goal %s",
                        a.getSpecies().name(), a.getAgeMonths(), a.getWeightKg(), a.getGoal().name()))
                .collect(Collectors.joining("; "));
        return "Farm goal: " + farm.getGoal().name() + ". Animals: " + countText + "."
                + (details.isEmpty() ? "" : " Details: " + details + ".");
    }

    /** Prompt for the free-form farm assistant. */
    public static String assistantPrompt(String farmContext, String question, Language language) {
        String body = "Farm context: " + farmContext + SEPARATOR
                + "Farmer question: " + question + SEPARATOR
                + "Answer briefly and practically. If the question is not about cow or goat farming, politely decline.";
        return withSystemInstruction(body, language);
    }

    /** Prompt asking to explain one roadmap step to a beginner. */
    public static String roadmapStepPrompt(String stepText, Language language) {
        String body = "Roadmap step: " + stepText + SEPARATOR
                + "Explain this step to a beginner farmer in three or four short, practical sentences.";
        return withSystemInstruction(body, language);
    }
}

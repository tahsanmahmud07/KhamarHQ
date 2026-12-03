package com.khamar.config;

import com.khamar.domain.enums.Severity;
import com.khamar.domain.enums.Species;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Symptom rules from {@code config/health-rules.properties}.
 * <pre>
 * cow.symptoms=fever,bloating                 (symptom keys offered for the species)
 * red-flags=bloating                          (symptoms that always mean "call a vet now")
 * symptom.fever.severity=MODERATE
 * symptom.fever.issues=infection              (i18n keys issue.*)
 * symptom.fever.first-aid=isolate             (i18n keys firstaid.*)
 * </pre>
 * Every symptom listed for a supported species is validated on creation (fail fast).
 */
public final class HealthRules {

    public static final String RESOURCE = "config/health-rules.properties";

    /** Rule for one symptom. */
    public record SymptomRule(String key, Severity severity, List<String> issues, List<String> firstAid) {
    }

    private final Map<Species, List<String>> symptomsBySpecies = new EnumMap<>(Species.class);
    private final Map<String, SymptomRule> rules = new HashMap<>();
    private final Set<String> redFlags;

    public HealthRules(AppConfig config) {
        for (Species species : Species.values()) {
            if (!species.isSupported()) {
                symptomsBySpecies.put(species, List.of());
                continue;
            }
            List<String> symptoms = config.requireList(species.configKey() + ".symptoms");
            symptomsBySpecies.put(species, symptoms);
            for (String symptom : symptoms) {
                rules.computeIfAbsent(symptom, s -> new SymptomRule(s,
                        config.requireEnum("symptom." + s + ".severity", Severity.class),
                        config.requireList("symptom." + s + ".issues"),
                        config.requireList("symptom." + s + ".first-aid")));
            }
        }
        this.redFlags = Set.copyOf(config.requireList("red-flags"));
    }

    public static HealthRules load() {
        return new HealthRules(AppConfig.load(RESOURCE));
    }

    /** @return the ordered symptom keys for the species (empty for unsupported species). */
    public List<String> symptomsFor(Species species) {
        return symptomsBySpecies.getOrDefault(species, List.of());
    }

    /** @return the rule for a symptom key, or {@code null} if unknown. */
    public SymptomRule rule(String symptomKey) {
        return rules.get(symptomKey);
    }

    public boolean isRedFlag(String symptomKey) {
        return redFlags.contains(symptomKey);
    }

    /** @return all distinct symptom keys known to the rules. */
    public Set<String> allSymptoms() {
        return Set.copyOf(rules.keySet());
    }
}

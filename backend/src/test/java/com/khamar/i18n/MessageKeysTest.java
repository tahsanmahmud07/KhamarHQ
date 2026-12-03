package com.khamar.i18n;

import com.khamar.config.FeedRules;
import com.khamar.config.HealthRules;
import com.khamar.config.RoadmapConfig;
import com.khamar.config.VaccineScheduleConfig;
import com.khamar.config.VetContacts;
import com.khamar.domain.VaccineDose;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Language;
import com.khamar.domain.enums.Species;
import com.khamar.util.DoseFilter;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

class MessageKeysTest {

    private final MessageSource messages = new MessageSource();

    @Test
    void englishAndBanglaHaveIdenticalKeySets() {
        Set<String> en = messages.keys(Language.EN);
        Set<String> bn = messages.keys(Language.BN);

        Set<String> missingInBn = new TreeSet<>(en);
        missingInBn.removeAll(bn);
        Set<String> missingInEn = new TreeSet<>(bn);
        missingInEn.removeAll(en);

        assertTrue(missingInBn.isEmpty(), "Keys missing in messages_bn.properties: " + missingInBn);
        assertTrue(missingInEn.isEmpty(), "Keys missing in messages_en.properties: " + missingInEn);
    }

    @Test
    void everyConfiguredKeyExistsInBothLanguagesAndContainsNoDoses() {
        FeedRules feedRules = FeedRules.load();
        VaccineScheduleConfig vaccines = VaccineScheduleConfig.defaults();
        RoadmapConfig roadmap = RoadmapConfig.load();
        HealthRules health = HealthRules.load();
        VetContacts vet = VetContacts.load();

        for (Language lang : Language.values()) {
            assertKeyPresent(lang, vet.hintKey());
            for (Species s : Species.values()) {
                if (!s.isSupported()) {
                    continue;
                }
                for (String feed : feedRules.mix(s)) {
                    assertKeyPresent(lang, MessageKeys.FEED_PREFIX + feed);
                }
                for (VaccineDose dose : vaccines.dosesFor(s)) {
                    assertKeyPresent(lang, dose.vaccineName());
                }
                for (String symptom : health.symptomsFor(s)) {
                    assertKeyPresent(lang, MessageKeys.SYMPTOM_PREFIX + symptom);
                    HealthRules.SymptomRule rule = health.rule(symptom);
                    for (String issue : rule.issues()) {
                        assertKeyPresent(lang, MessageKeys.ISSUE_PREFIX + issue);
                    }
                    for (String step : rule.firstAid()) {
                        String text = assertKeyPresent(lang, MessageKeys.FIRST_AID_PREFIX + step);
                        assertFalse(DoseFilter.containsDose(text), "Dose pattern found in " + step + ": " + text);
                    }
                }
            }
            for (Goal g : Goal.values()) {
                for (RoadmapConfig.RoadmapStep step : roadmap.steps(g)) {
                    assertKeyPresent(lang, step.messageKey());
                }
            }
        }
    }

    private String assertKeyPresent(Language lang, String key) {
        assertTrue(messages.has(lang, key), "Missing key '" + key + "' for language " + lang);
        String value = messages.get(lang, key);
        assertFalse(value.isBlank(), "Blank value for key '" + key + "' in language " + lang);
        return value;
    }
}

package com.khamar.service;

import com.khamar.ai.AIService;
import com.khamar.ai.MockAIService;
import com.khamar.domain.enums.Language;
import com.khamar.domain.enums.Severity;
import com.khamar.domain.enums.Species;
import com.khamar.exception.AIException;
import com.khamar.exception.InvalidInputException;
import com.khamar.exception.UnsupportedSpeciesException;
import com.khamar.i18n.MessageKeys;
import com.khamar.i18n.MessageSource;
import com.khamar.util.DoseFilter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class HealthGuideTest {

    private final MessageSource messages = new MessageSource();

    @Test
    void redFlagSetsCallVetNowAndEmergencyAndIncludesDisclaimer() {
        HealthGuide guide = new HealthGuide(new MockAIService());
        HealthAdvice advice = guide.suggest(Species.COW, List.of("bloating", "fever"), Language.EN);

        assertTrue(advice.callVetNow());
        assertEquals(Severity.EMERGENCY, advice.severity());
        assertEquals(messages.get(Language.EN, MessageKeys.HEALTH_DISCLAIMER), advice.disclaimer());
        assertFalse(advice.vetContactHint().isBlank());
        assertFalse(DoseFilter.containsDose(advice.fullText()));
    }

    @Test
    void mildSymptomDoesNotSetCallVetNow() {
        HealthGuide guide = new HealthGuide(new MockAIService());
        HealthAdvice advice = guide.suggest(Species.GOAT, List.of("not-eating"), Language.BN);

        assertFalse(advice.callVetNow());
        assertEquals(Severity.MILD, advice.severity());
        assertEquals(messages.get(Language.BN, MessageKeys.HEALTH_DISCLAIMER), advice.disclaimer());
        assertFalse(DoseFilter.containsDose(advice.fullText()));
    }

    @Test
    void unsafeAiResponseWithDoseIsDropped() {
        AIService unsafeAi = (prompt, lang) -> "Give 10 ml of medicine by injection immediately.";
        HealthGuide guide = new HealthGuide(unsafeAi);

        HealthAdvice advice = guide.suggest(Species.COW, List.of("fever"), Language.EN);
        assertNull(advice.aiExplanation());
        assertFalse(DoseFilter.containsDose(advice.fullText()));
        assertEquals(messages.get(Language.EN, MessageKeys.HEALTH_DISCLAIMER), advice.disclaimer());
    }

    @Test
    void aiFailureFallsBackToRuleBasedAdviceOnly() {
        AIService failingAi = (prompt, lang) -> {
            throw new AIException("offline");
        };
        HealthGuide guide = new HealthGuide(failingAi);

        HealthAdvice advice = guide.suggest(Species.COW, List.of("diarrhea"), Language.EN);
        assertNull(advice.aiExplanation());
        assertFalse(advice.possibleIssues().isEmpty());
        assertFalse(advice.firstAidSteps().isEmpty());
        assertEquals(messages.get(Language.EN, MessageKeys.HEALTH_DISCLAIMER), advice.disclaimer());
    }

    @Test
    void promptIncludesSystemInstructionForbiddingDosesAndDiagnoses() {
        AtomicReference<String> capturedPrompt = new AtomicReference<>();
        AIService spy = (prompt, lang) -> {
            capturedPrompt.set(prompt);
            return "Keep the animal calm and hydrated.";
        };
        HealthGuide guide = new HealthGuide(spy);
        guide.suggest(Species.COW, List.of("fever"), Language.EN);

        String prompt = capturedPrompt.get();
        assertNotNull(prompt);
        assertTrue(prompt.contains("Respond in English"));
        assertTrue(prompt.toLowerCase().contains("never name medicines with doses"));
        assertTrue(prompt.toLowerCase().contains("never state a diagnosis"));
    }

    @Test
    void rejectsEmptySymptomsAndSheep() {
        HealthGuide guide = new HealthGuide(new MockAIService());
        assertThrows(InvalidInputException.class, () -> guide.suggest(Species.COW, List.of(), Language.EN));
        assertThrows(UnsupportedSpeciesException.class, () -> guide.suggest(Species.SHEEP, List.of("fever"), Language.EN));
    }
}

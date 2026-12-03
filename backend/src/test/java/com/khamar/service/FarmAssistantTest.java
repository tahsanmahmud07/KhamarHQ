package com.khamar.service;

import com.khamar.ai.AIService;
import com.khamar.ai.MockAIService;
import com.khamar.domain.Cow;
import com.khamar.domain.Farm;
import com.khamar.domain.Goat;
import com.khamar.domain.enums.Goal;
import com.khamar.domain.enums.Language;
import com.khamar.exception.AIException;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.i18n.MessageSource;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class FarmAssistantTest {

    private final MessageSource messages = new MessageSource();

    private Farm sampleFarm() {
        Farm farm = new Farm("owner-secret", "Rahim's Private Farm 01712345678", Goal.DAIRY, new BigDecimal("200000"));
        farm.addAnimal(new Cow("SecretCowName", Goal.DAIRY, 24, 280.0, LocalDate.of(2026, 1, 1)));
        farm.addAnimal(new Goat("SecretGoatName", Goal.GOAT_MEAT, 10, 20.0, LocalDate.of(2026, 1, 1)));
        return farm;
    }

    @Test
    void answersFarmingQuestionsWithMockAiService() {
        FarmAssistant assistant = new FarmAssistant(new MockAIService());
        String answer = assistant.ask(sampleFarm(), "How should I keep my dairy cow shed clean?", Language.EN);
        assertFalse(answer.isBlank());
        assertNotEquals(messages.get(Language.EN, MessageKeys.ASSISTANT_OFF_TOPIC), answer);
        assertNotEquals(messages.get(Language.EN, MessageKeys.ASSISTANT_FALLBACK), answer);
    }

    @Test
    void refusesOffTopicQuestionsWithoutCallingAi() {
        AIService failIfCalled = (prompt, lang) -> {
            fail("AI should not be called for off-topic questions");
            return "";
        };
        FarmAssistant assistant = new FarmAssistant(failIfCalled);
        String answer = assistant.ask(sampleFarm(), "Who won the cricket world cup?", Language.EN);
        assertEquals(messages.get(Language.EN, MessageKeys.ASSISTANT_OFF_TOPIC), answer);
    }

    @Test
    void fallsBackOnAIException() {
        AIService brokenAi = (prompt, lang) -> {
            throw new AIException("quota exceeded");
        };
        FarmAssistant assistant = new FarmAssistant(brokenAi);
        String answer = assistant.ask(sampleFarm(), "How much water does a cow need?", Language.BN);
        assertEquals(messages.get(Language.BN, MessageKeys.ASSISTANT_FALLBACK), answer);
    }

    @Test
    void contextAndPromptContainNoPersonalData() {
        AtomicReference<String> captured = new AtomicReference<>();
        AIService spy = (prompt, lang) -> {
            captured.set(prompt);
            return "Provide clean water and shade for your cow.";
        };
        Farm farm = sampleFarm();
        FarmAssistant assistant = new FarmAssistant(spy);

        String context = assistant.buildContext(farm);
        assertFalse(context.contains("Rahim"));
        assertFalse(context.contains("SecretCowName"));
        assertFalse(context.contains("SecretGoatName"));
        assertFalse(context.contains("01712345678"));
        assertFalse(context.contains("owner-secret"));
        assertTrue(context.contains("COW"));
        assertTrue(context.contains("GOAT"));
        assertTrue(context.contains("DAIRY"));

        assistant.ask(farm, "My cow is warm, call me at 01799998888 or rahim@example.com", Language.EN);
        String prompt = captured.get();
        assertNotNull(prompt);
        assertFalse(prompt.contains("01799998888"));
        assertFalse(prompt.contains("rahim@example.com"));
        assertFalse(prompt.contains("SecretCowName"));
    }

    @Test
    void replacesUnsafeAiAnswerContainingDose() {
        AIService unsafeAi = (prompt, lang) -> "Give 5 mg of antibiotic daily.";
        FarmAssistant assistant = new FarmAssistant(unsafeAi);
        String answer = assistant.ask(sampleFarm(), "My cow has fever, what should I do?", Language.EN);
        assertEquals(messages.get(Language.EN, MessageKeys.ASSISTANT_UNSAFE), answer);
    }

    @Test
    void rejectsEmptyQuestion() {
        FarmAssistant assistant = new FarmAssistant(new MockAIService());
        assertThrows(InvalidInputException.class, () -> assistant.ask(sampleFarm(), "   ", Language.EN));
    }
}

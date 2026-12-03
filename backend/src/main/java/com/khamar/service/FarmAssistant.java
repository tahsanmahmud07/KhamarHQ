package com.khamar.service;

import com.khamar.ai.AIService;
import com.khamar.ai.PromptTemplates;
import com.khamar.config.AssistantRules;
import com.khamar.domain.Farm;
import com.khamar.domain.enums.Language;
import com.khamar.exception.AIException;
import com.khamar.exception.InvalidInputException;
import com.khamar.i18n.MessageKeys;
import com.khamar.i18n.MessageSource;
import com.khamar.util.DoseFilter;
import com.khamar.util.PiiMasker;
import com.khamar.util.Validation;

import java.util.Objects;

/**
 * Free-form beginner Q&amp;A. The prompt contains an anonymous farm context (species counts, ages, weights, goal;
 * never names, phone numbers or e-mail addresses) and the PII-masked question. Off-topic questions are refused
 * locally; answers containing doses or prescriptions are replaced; on {@link AIException} a localized fallback
 * pointing to the guides and a veterinarian is returned.
 */
public final class FarmAssistant {

    private final AIService aiService;
    private final AssistantRules rules;
    private final MessageSource messages;

    public FarmAssistant(AIService aiService) {
        this(aiService, AssistantRules.load(), new MessageSource());
    }

    public FarmAssistant(AIService aiService, AssistantRules rules, MessageSource messages) {
        this.aiService = Objects.requireNonNull(aiService, "aiService");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public String ask(Farm farm, String question, Language language) {
        Validation.requireNonNull(farm, "farm");
        Language lang = language == null ? Language.EN : language;
        if (question == null || question.isBlank()) {
            throw new InvalidInputException(MessageKeys.ERROR_QUESTION_EMPTY);
        }
        String trimmed = question.trim();
        if (trimmed.length() > rules.maxQuestionLength()) {
            throw new InvalidInputException(MessageKeys.ERROR_QUESTION_TOO_LONG, String.valueOf(rules.maxQuestionLength()));
        }
        if (!rules.isFarmingTopic(trimmed)) {
            return messages.get(lang, MessageKeys.ASSISTANT_OFF_TOPIC);
        }
        String prompt = PromptTemplates.assistantPrompt(buildContext(farm), PiiMasker.mask(trimmed), lang);
        try {
            String answer = aiService.ask(prompt, lang);
            return DoseFilter.isSafe(answer) ? answer.trim() : messages.get(lang, MessageKeys.ASSISTANT_UNSAFE);
        } catch (AIException e) {
            return messages.get(lang, MessageKeys.ASSISTANT_FALLBACK);
        }
    }

    /** @return the anonymous context summary sent to the AI for this farm. */
    public String buildContext(Farm farm) {
        Validation.requireNonNull(farm, "farm");
        return PiiMasker.mask(PromptTemplates.farmContext(farm));
    }
}
